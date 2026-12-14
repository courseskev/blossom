package com.blossom.model;

/**
 * Unica fuente del discriminador en el backend. Sus nombres deben coincidir
 * exactamente con los @DiscriminatorValue de ShippedOrder y PickupOrder, y con
 * las constantes DELIVERY_TYPE del frontend (src/api/contracts.js).
 */
public enum DeliveryType {
    SHIPPED,
    PICKUP
}
