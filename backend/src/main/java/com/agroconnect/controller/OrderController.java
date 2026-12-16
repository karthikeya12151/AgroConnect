package com.agroconnect.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.agroconnect.dto.OrderRequest;
import com.agroconnect.dto.OrderResponse;
import com.agroconnect.entity.OrderStatus;
import com.agroconnect.service.OrderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // Buyer places an order
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse placeOrder(
            @Valid @RequestBody OrderRequest request,
            Principal principal) {

        return orderService.placeOrder(
                request, principal.getName());
    }

    // Buyer views order history
    @GetMapping("/my-orders")
    public List<OrderResponse> getMyOrders(
            Principal principal) {

        return orderService.getMyOrders(
                principal.getName());
    }

    // Farmer views received orders
    @GetMapping("/received")
    public List<OrderResponse> getReceivedOrders(
            Principal principal) {

        return orderService.getReceivedOrders(
                principal.getName());
    }

    // Buyer or farmer views a particular order
    @GetMapping("/{orderId}")
    public OrderResponse getOrderById(
            @PathVariable Long orderId,
            Principal principal) {

        return orderService.getOrderById(
                orderId, principal.getName());
    }

    // Buyer or farmer updates an order status
    @PatchMapping("/{orderId}/status")
    public OrderResponse updateOrderStatus(
            @PathVariable Long orderId,
            @RequestParam @jakarta.validation.constraints.NotNull OrderStatus status,
            Principal principal) {

        return orderService.updateOrderStatus(
                orderId, status, principal.getName());
    }
}