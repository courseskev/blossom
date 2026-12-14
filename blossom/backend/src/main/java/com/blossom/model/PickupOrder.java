package com.blossom.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.math.BigDecimal;

/**
 * Orden con retiro en punto fisico. Vive en la tabla "orders" con
 * order_type = 'PICKUP'; no tiene tabla propia.
 */
@Entity
@DiscriminatorValue("PICKUP")
public class PickupOrder extends Order {

    @Column(name = "pickup_location", length = 200)
    private String pickupLocation;

    protected PickupOrder() {
        // requerido por JPA
    }

    public PickupOrder(User user, String pickupLocation) {
        super(user);
        this.pickupLocation = pickupLocation;
    }

    /** Sin envio: el total es exactamente el subtotal de las lineas. */
    @Override
    public BigDecimal calculateTotal() {
        return getItemsSubtotal();
    }

    @Override
    public DeliveryType getDeliveryType() {
        return DeliveryType.PICKUP;
    }

    public String getPickupLocation() {
        return pickupLocation;
    }

    public void setPickupLocation(String pickupLocation) {
        this.pickupLocation = pickupLocation;
    }
}
