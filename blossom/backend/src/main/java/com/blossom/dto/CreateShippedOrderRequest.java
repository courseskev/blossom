package com.blossom.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Orden con envio a domicilio: la direccion es obligatoria. */
@Schema(description = "Orden con envio a domicilio")
public class CreateShippedOrderRequest extends CreateOrderRequest {

    @NotBlank(message = "La direccion de envio es obligatoria")
    @Size(max = 300, message = "La direccion no puede superar 300 caracteres")
    private String shippingAddress;

    public String getShippingAddress() {
        return shippingAddress;
    }

    public void setShippingAddress(String shippingAddress) {
        this.shippingAddress = shippingAddress;
    }
}
