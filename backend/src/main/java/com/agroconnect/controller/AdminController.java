
package com.agroconnect.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.agroconnect.dto.AdminDashboardStatsResponse;
import com.agroconnect.dto.OrderResponse;
import com.agroconnect.dto.ProductResponse;
import com.agroconnect.dto.UserResponse;
import com.agroconnect.service.AdminService;
import com.agroconnect.service.OrderService;
import com.agroconnect.service.ProductService;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final ProductService productService;
    private final OrderService orderService;

    public AdminController(
            AdminService adminService,
            ProductService productService,
            OrderService orderService) {

        this.adminService = adminService;
        this.productService = productService;
        this.orderService = orderService;
    }

    // Admin dashboard statistics
    @GetMapping("/dashboard/stats")
    public ResponseEntity<AdminDashboardStatsResponse> getDashboardStats() {

        return ResponseEntity.ok(
                adminService.getDashboardStats());
    }

    // View all registered users
    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getAllUsers() {

        return ResponseEntity.ok(
                adminService.getAllUsers());
    }

    // View a particular user
    @GetMapping("/users/{userId}")
    public ResponseEntity<UserResponse> getUserById(
            @PathVariable Long userId) {

        return ResponseEntity.ok(
                adminService.getUserById(userId));
    }

    // Enable or disable a user account
    @PatchMapping("/users/{userId}/status")
    public ResponseEntity<UserResponse> updateUserStatus(
            @PathVariable Long userId,
            @RequestParam boolean enabled) {

        return ResponseEntity.ok(
                adminService.updateUserStatus(userId, enabled));
    }

    // Delete a user
    @DeleteMapping("/users/{userId}")
    public ResponseEntity<Void> deleteUser(
            @PathVariable Long userId) {

        adminService.deleteUser(userId);

        return ResponseEntity.noContent().build();
    }

    // View all products as admin
    @GetMapping("/products")
    public ResponseEntity<List<ProductResponse>> getAllProducts() {

        return ResponseEntity.ok(
                productService.getAllProductsForAdmin());
    }

    // Delete any product as admin
    @DeleteMapping("/products/{productId}")
    public ResponseEntity<Void> deleteProduct(
            @PathVariable Long productId) {

        productService.adminDeleteProduct(productId);

        return ResponseEntity.noContent().build();
    }

    // View all orders as admin
    @GetMapping("/orders")
    public ResponseEntity<List<OrderResponse>> getAllOrders() {

        return ResponseEntity.ok(
                orderService.getAllOrdersForAdmin());
    }
}
