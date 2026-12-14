package com.blossom.dto;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * Peticion de creacion de orden, polimorfica como el modelo.
 *
 * El campo deliveryType hace de discriminador en el JSON y elige la variante, de
 * modo que cada canal de entrega declara sus propios campos obligatorios. La
 * alternativa -- un unico DTO con direccion y punto de retiro ambos opcionales --
 * trasladaria al servicio una validacion condicional que aqui resuelve Jackson
 * junto con @Valid.
 */
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "deliveryType",
        visible = true)
@JsonSubTypes({
        @JsonSubTypes.Type(value = CreateShippedOrderRequest.class, name = "SHIPPED"),
        @JsonSubTypes.Type(value = CreatePickupOrderRequest.class, name = "PICKUP")
})
@Schema(
        description = "Orden a crear. El campo deliveryType determina los demas campos requeridos.",
        discriminatorProperty = "deliveryType",
        oneOf = {CreateShippedOrderRequest.class, CreatePickupOrderRequest.class})
public abstract class CreateOrderRequest {

    @NotEmpty(message = "La orden debe tener al menos un producto")
    @Valid
    private List<OrderItemRequest> items;

    public List<OrderItemRequest> getItems() {
        return items;
    }

    public void setItems(List<OrderItemRequest> items) {
        this.items = items;
    }
}
