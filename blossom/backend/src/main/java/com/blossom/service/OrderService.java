package com.blossom.service;

import com.blossom.dto.CreateOrderRequest;
import com.blossom.dto.CreatePickupOrderRequest;
import com.blossom.dto.CreateShippedOrderRequest;
import com.blossom.dto.OrderItemRequest;
import com.blossom.dto.OrderResponse;
import com.blossom.dto.PageResponse;
import com.blossom.exception.BusinessRuleException;
import com.blossom.exception.ForbiddenOperationException;
import com.blossom.exception.ResourceNotFoundException;
import com.blossom.model.Order;
import com.blossom.model.OrderItem;
import com.blossom.model.PickupOrder;
import com.blossom.model.Product;
import com.blossom.model.ShippedOrder;
import com.blossom.model.User;
import com.blossom.repository.OrderRepository;
import com.blossom.repository.ProductRepository;
import com.blossom.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final BigDecimal shippingCost;

    public OrderService(OrderRepository orderRepository,
                        ProductRepository productRepository,
                        UserRepository userRepository,
                        @Value("${app.orders.shipping-cost}") BigDecimal shippingCost) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.shippingCost = shippingCost;
    }

    /**
     * Crea la orden del usuario autenticado y descuenta el stock.
     *
     * Toda la operacion va en una transaccion: si una linea falla por falta de
     * stock, no queda ni la orden a medias ni el stock descontado de las lineas
     * anteriores.
     */
    @Transactional
    public OrderResponse create(String email, CreateOrderRequest request) {
        User user = requireUser(email);
        Order order = newOrderFor(user, request);

        for (OrderItemRequest line : request.getItems()) {
            Product product = productRepository.findById(line.productId())
                    .orElseThrow(() -> ResourceNotFoundException.of("Producto", line.productId()));

            if (product.getStock() < line.quantity()) {
                throw new BusinessRuleException(
                        "Stock insuficiente de '%s': quedan %d unidades y se piden %d"
                                .formatted(product.getName(), product.getStock(), line.quantity()));
            }
            product.setStock(product.getStock() - line.quantity());

            // El precio se copia ahora: el historial debe reflejar lo que se pago,
            // no lo que cueste el producto en el futuro.
            order.addItem(new OrderItem(product, line.quantity(), product.getPrice()));
        }

        return OrderResponse.from(orderRepository.save(order));
    }

    public PageResponse<OrderResponse> historyOf(String email, Pageable pageable) {
        User user = requireUser(email);
        return PageResponse.of(
                orderRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), pageable),
                OrderResponse::from);
    }

    /** Una orden solo es visible para quien la hizo. */
    public OrderResponse findById(String email, Long orderId) {
        User user = requireUser(email);
        Order order = orderRepository.findWithItemsById(orderId)
                .orElseThrow(() -> ResourceNotFoundException.of("Orden", orderId));

        if (!order.getUser().getId().equals(user.getId())) {
            throw new ForbiddenOperationException("La orden no pertenece al usuario autenticado");
        }
        return OrderResponse.from(order);
    }

    /** El subtipo concreto lo decide la variante del DTO, sin condicionales dispersos. */
    private Order newOrderFor(User user, CreateOrderRequest request) {
        if (request instanceof CreateShippedOrderRequest shipped) {
            return new ShippedOrder(user, shipped.getShippingAddress().trim(), shippingCost);
        }
        if (request instanceof CreatePickupOrderRequest pickup) {
            return new PickupOrder(user, pickup.getPickupLocation().trim());
        }
        throw new IllegalStateException(
                "Tipo de entrega no soportado: " + request.getClass().getSimpleName());
    }

    private User requireUser(String email) {
        return userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> ResourceNotFoundException.of("Usuario", email));
    }
}
