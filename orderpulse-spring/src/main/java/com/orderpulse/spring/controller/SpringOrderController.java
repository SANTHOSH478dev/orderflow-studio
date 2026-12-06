package com.orderpulse.spring.controller;

import com.orderpulse.spring.model.OrderEntity;
import com.orderpulse.spring.model.OrderStatus;
import com.orderpulse.spring.service.SpringOrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class SpringOrderController {

    private final SpringOrderService orderService;

    public SpringOrderController(SpringOrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public Page<OrderEntity> listOrders(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) OrderStatus status) {
        return orderService.listOrders(status, page, size);
    }

    @GetMapping("/{id}")
    public Map<String, Object> getOrder(@PathVariable Long id) {
        return Map.of(
                "order", orderService.getOrder(id),
                "history", orderService.getHistory(id)
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderEntity createOrder(@Valid @RequestBody OrderRequest request) {
        return orderService.createOrder(
                request.customerName(), request.productName(), request.quantity(), request.totalAmount());
    }

    @PutMapping("/{id}")
    public OrderEntity updateDetails(@PathVariable Long id, @Valid @RequestBody OrderRequest request) {
        return orderService.updateDetails(
                id, request.customerName(), request.productName(), request.quantity(), request.totalAmount());
    }

    @PatchMapping("/{id}/status")
    public OrderEntity updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return orderService.updateStatus(id, request.status());
    }

    @DeleteMapping("/{id}")
    public OrderEntity cancelOrder(@PathVariable Long id) {
        return orderService.updateStatus(id, OrderStatus.CANCELLED);
    }

    public record OrderRequest(
            @NotBlank String customerName,
            @NotBlank String productName,
            @Min(1) int quantity,
            @NotNull @DecimalMin("0.00") BigDecimal totalAmount) {
    }

    public record StatusRequest(@NotNull OrderStatus status) {
    }
}
