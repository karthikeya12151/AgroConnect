
package com.agroconnect.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.agroconnect.dto.UserResponse;
import com.agroconnect.dto.AdminDashboardStatsResponse;
import com.agroconnect.entity.User;
import com.agroconnect.entity.Role;
import com.agroconnect.entity.OrderStatus;
import com.agroconnect.repository.UserRepository;
import com.agroconnect.repository.ProductRepository;
import com.agroconnect.repository.OrderRepository;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    public AdminService(
            UserRepository userRepository,
            ProductRepository productRepository,
            OrderRepository orderRepository) {

        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    // Dashboard statistics
    @Transactional(readOnly = true)
    public AdminDashboardStatsResponse getDashboardStats() {

        long totalUsers = userRepository.count();

        long totalFarmers = userRepository.countByRole(Role.FARMER);

        long totalBuyers = userRepository.countByRole(Role.BUYER);

        long totalAdmins = userRepository.countByRole(Role.ADMIN);

        long enabledUsers = userRepository.countByEnabled(true);

        long disabledUsers = userRepository.countByEnabled(false);

        long totalProducts = productRepository.count();

        long availableProducts =
                productRepository.countByStatus("AVAILABLE");

        long outOfStockProducts =
                productRepository.countByStatus("OUT_OF_STOCK");

        long totalOrders = orderRepository.count();

        long pendingOrders =
                orderRepository.countByStatus(OrderStatus.PENDING);

        long completedOrders =
                orderRepository.countByStatus(OrderStatus.DELIVERED);

        return new AdminDashboardStatsResponse(
                totalUsers,
                totalFarmers,
                totalBuyers,
                totalAdmins,
                enabledUsers,
                disabledUsers,
                totalProducts,
                availableProducts,
                outOfStockProducts,
                totalOrders,
                pendingOrders,
                completedOrders
        );
    }

    // View all registered users
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // View a particular user
    @Transactional(readOnly = true)
    public UserResponse getUserById(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        return mapToResponse(user);
    }

    // Enable or disable a user account
    @Transactional
    public UserResponse updateUserStatus(
            Long userId, boolean enabled) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        user.setEnabled(enabled);

        User updatedUser = userRepository.save(user);

        return mapToResponse(updatedUser);
    }

    // Delete a user
    @Transactional
    public void deleteUser(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        userRepository.delete(user);
    }

    // Convert User entity to UserResponse DTO
    private UserResponse mapToResponse(User user) {

        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.isEnabled(),
                user.getCreatedAt()
        );
    }
}
