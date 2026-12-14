package com.blossom.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Orden con retiro en tienda: el punto de retiro es obligatorio. */
@Schema(description = "Orden con retiro en punto fisico")
public class CreatePickupOrderRequest extends CreateOrderRequest {

    @NotBlank(message = "El punto de retiro es obligatorio")
    @Size(max = 200, message = "El punto de retiro no puede superar 200 caracteres")
    private String pickupLocation;

    public String getPickupLocation() {
        return pickupLocation;
    }

    public void setPickupLocation(String pickupLocation) {
        this.pickupLocation = pickupLocation;
    }
}
