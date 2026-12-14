package com.blossom.repository;

import com.blossom.AbstractDataJpaTest;
import com.blossom.model.Order;
import com.blossom.model.OrderItem;
import com.blossom.model.PickupOrder;
import com.blossom.model.Product;
import com.blossom.model.ShippedOrder;
import com.blossom.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * El historial es una consulta polimorfica real: un unico metodo devuelve los dos
 * subtipos, cada uno con su estado propio.
 */
class OrderRepositoryIT extends AbstractDataJpaTest {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    private User owner;
    private User stranger;
    private Product product;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        userRepository.deleteAll();
        productRepository.deleteAll();

        owner = userRepository.save(new User("owner@blossom.test", "$2a$10$hash", "Owner"));
        stranger = userRepository.save(new User("stranger@blossom.test", "$2a$10$hash", "Stranger"));
        product = productRepository.save(
                new Product("Producto", "desc", "books", new BigDecimal("20.00"), 100));
    }

    private Order saveShipped(User user, String address) {
        ShippedOrder order = new ShippedOrder(user, address, new BigDecimal("5.00"));
        order.addItem(new OrderItem(product, 2, new BigDecimal("20.00")));
        return orderRepository.save(order);
    }

    private Order savePickup(User user, String location) {
        PickupOrder order = new PickupOrder(user, location);
        order.addItem(new OrderItem(product, 1, new BigDecimal("20.00")));
        return orderRepository.save(order);
    }

    @Test
    void historyReturnsBothSubtypesWithTheirOwnState() {
        saveShipped(owner, "Calle 1");
        savePickup(owner, "Tienda Centro");

        Page<Order> history =
                orderRepository.findByUserIdOrderByCreatedAtDesc(owner.getId(), PageRequest.of(0, 10));

        assertThat(history.getTotalElements()).isEqualTo(2);
        assertThat(history.getContent())
                .hasAtLeastOneElementOfType(ShippedOrder.class)
                .hasAtLeastOneElementOfType(PickupOrder.class);

        ShippedOrder shipped = (ShippedOrder) history.getContent().stream()
                .filter(ShippedOrder.class::isInstance).findFirst().orElseThrow();
        PickupOrder pickup = (PickupOrder) history.getContent().stream()
                .filter(PickupOrder.class::isInstance).findFirst().orElseThrow();

        assertThat(shipped.getShippingAddress()).isEqualTo("Calle 1");
        assertThat(shipped.calculateTotal()).isEqualByComparingTo("45.00");
        assertThat(pickup.getPickupLocation()).isEqualTo("Tienda Centro");
        assertThat(pickup.calculateTotal()).isEqualByComparingTo("20.00");
    }

    @Test
    void historyOnlyContainsTheOrdersOfThatUser() {
        saveShipped(owner, "Calle 1");
        saveShipped(stranger, "Calle 2");

        Page<Order> history =
                orderRepository.findByUserIdOrderByCreatedAtDesc(owner.getId(), PageRequest.of(0, 10));

        assertThat(history.getContent()).hasSize(1);
        assertThat(history.getContent().get(0).getUser().getId()).isEqualTo(owner.getId());
    }

    @Test
    void historyOfUserWithoutOrdersIsEmpty() {
        Page<Order> history =
                orderRepository.findByUserIdOrderByCreatedAtDesc(owner.getId(), PageRequest.of(0, 10));

        assertThat(history.getContent()).isEmpty();
        assertThat(history.getTotalElements()).isZero();
    }

    @Test
    void historyIsPaginated() {
        saveShipped(owner, "Calle 1");
        savePickup(owner, "Tienda Centro");
        savePickup(owner, "Tienda Norte");

        Page<Order> firstPage =
                orderRepository.findByUserIdOrderByCreatedAtDesc(owner.getId(), PageRequest.of(0, 2));

        assertThat(firstPage.getContent()).hasSize(2);
        assertThat(firstPage.getTotalElements()).isEqualTo(3);
        assertThat(firstPage.getTotalPages()).isEqualTo(2);
    }

    @Test
    void loadsItemsAndProductsInOneGoWithEntityGraph() {
        Order saved = saveShipped(owner, "Calle 1");

        Order found = orderRepository.findWithItemsById(saved.getId()).orElseThrow();

        assertThat(found).isInstanceOf(ShippedOrder.class);
        assertThat(found.getItems()).hasSize(1);
        // El producto viene resuelto por el @EntityGraph, no por una consulta extra.
        assertThat(found.getItems().get(0).getProduct().getName()).isEqualTo("Producto");
    }
}
