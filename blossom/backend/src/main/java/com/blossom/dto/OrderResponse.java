package com.blossom.dto;

import com.blossom.model.DeliveryType;
import com.blossom.model.Order;
import com.blossom.model.PickupOrder;
import com.blossom.model.ShippedOrder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Respuesta de orden.
 *
 * Se devuelve un unico tipo con los campos de ambos canales anulables, en lugar
 * de una jerarquia como en la entrada. La razon es practica: quien consume el
 * historial recorre una lista mixta, y un campo nulo es mas facil de pintar que
 * discriminar la clase en cada iteracion. deliveryType sigue indicando que
 * campos vienen informados.
 */
public record OrderResponse(
        Long id,
        DeliveryType deliveryType,
        String status,
        BigDecimal itemsSubtotal,
        BigDecimal total,
        List<OrderItemResponse> items,
        Instant createdAt,

        // solo en SHIPPED
        String shippingAddress,
        BigDecimal shippingCost,
        String trackingNumber,

        // solo en PICKUP
        String pickupLocation) {

    public static OrderResponse from(Order order) {
        String shippingAddress = null;
        BigDecimal shippingCost = null;
        String trackingNumber = null;
        String pickupLocation = null;

        if (order instanceof ShippedOrder shipped) {
            shippingAddress = shipped.getShippingAddress();
            shippingCost = shipped.getShippingCost();
            trackingNumber = shipped.getTrackingNumber();
        } else if (order instanceof PickupOrder pickup) {
            pickupLocation = pickup.getPickupLocation();
        }

        return new OrderResponse(
                order.getId(),
                order.getDeliveryType(),
                order.getStatus().name(),
                order.getItemsSubtotal(),
                order.calculateTotal(),
                order.getItems().stream().map(OrderItemResponse::from).toList(),
                order.getCreatedAt(),
                shippingAddress,
                shippingCost,
                trackingNumber,
                pickupLocation);
    }
}
