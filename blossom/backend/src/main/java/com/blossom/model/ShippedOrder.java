package com.blossom.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.math.BigDecimal;

/**
 * Orden con envio a domicilio. Vive en la tabla "orders" con order_type = 'SHIPPED';
 * no tiene tabla propia.
 *
 * Las columnas son nullable en el esquema porque las comparte con PickupOrder, pero
 * el constructor las exige: la obligatoriedad vive en el modelo, no en el DDL.
 */
@Entity
@DiscriminatorValue("SHIPPED")
public class ShippedOrder extends Order {

    @Column(name = "shipping_address", length = 300)
    private String shippingAddress;

    @Column(name = "shipping_cost", precision = 12, scale = 2)
    private BigDecimal shippingCost;

    @Column(name = "tracking_number", length = 80)
    private String trackingNumber;

    protected ShippedOrder() {
        // requerido por JPA
    }

    public ShippedOrder(User user, String shippingAddress, BigDecimal shippingCost) {
        super(user);
        this.shippingAddress = shippingAddress;
        this.shippingCost = shippingCost;
    }

    /** El envio si suma al total. */
    @Override
    public BigDecimal calculateTotal() {
        BigDecimal cost = shippingCost != null ? shippingCost : BigDecimal.ZERO;
        return getItemsSubtotal().add(cost);
    }

    @Override
    public DeliveryType getDeliveryType() {
        return DeliveryType.SHIPPED;
    }

    public String getShippingAddress() {
        return shippingAddress;
    }

    public void setShippingAddress(String shippingAddress) {
        this.shippingAddress = shippingAddress;
    }

    public BigDecimal getShippingCost() {
        return shippingCost;
    }

    public void setShippingCost(BigDecimal shippingCost) {
        this.shippingCost = shippingCost;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public void setTrackingNumber(String trackingNumber) {
        this.trackingNumber = trackingNumber;
    }
}
