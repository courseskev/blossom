package com.blossom.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Entrada de creacion y actualizacion de producto.
 *
 * La validacion vive aqui y no en la entidad: la entidad describe lo que la base
 * acepta, el DTO lo que la API acepta. Asi un seed o una migracion no quedan
 * sujetos a las reglas del formulario.
 */
public record ProductRequest(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150, message = "El nombre no puede superar 150 caracteres")
        String name,

        @Size(max = 2000, message = "La descripcion no puede superar 2000 caracteres")
        String description,

        @NotBlank(message = "La categoria es obligatoria")
        @Size(max = 80, message = "La categoria no puede superar 80 caracteres")
        String category,

        @NotNull(message = "El precio es obligatorio")
        @DecimalMin(value = "0.0", inclusive = false, message = "El precio debe ser mayor que cero")
        @Digits(integer = 10, fraction = 2, message = "El precio admite como maximo 2 decimales")
        BigDecimal price,

        @NotNull(message = "El stock es obligatorio")
        @Min(value = 0, message = "El stock no puede ser negativo")
        Integer stock) {
}
