package com.blossom.controller;

import com.blossom.dto.CreateOrderRequest;
import com.blossom.dto.OrderResponse;
import com.blossom.dto.PageResponse;
import com.blossom.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Ordenes del usuario autenticado. El identificador del usuario sale siempre del
 * token, nunca del cuerpo o de la ruta, para que nadie pueda pedir en nombre de
 * otro ni leer su historial.
 */
@RestController
@RequestMapping("/api/orders")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear una orden",
            description = "El campo deliveryType selecciona la variante: SHIPPED exige "
                    + "shippingAddress y PICKUP exige pickupLocation.")
    public OrderResponse create(@AuthenticationPrincipal String email,
                                @Valid @RequestBody CreateOrderRequest request) {
        return orderService.create(email, request);
    }

    @GetMapping
    @Operation(summary = "Historial de ordenes del usuario autenticado")
    public PageResponse<OrderResponse> history(
            @AuthenticationPrincipal String email,
            @PageableDefault(size = 10) Pageable pageable) {
        return orderService.historyOf(email, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una orden propia")
    public OrderResponse findById(@AuthenticationPrincipal String email, @PathVariable Long id) {
        return orderService.findById(email, id);
    }
}
