
package com.agroconnect.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.agroconnect.dto.OrderRequest;
import com.agroconnect.dto.OrderResponse;
import com.agroconnect.entity.Order;
import com.agroconnect.entity.OrderStatus;
import com.agroconnect.entity.Product;
import com.agroconnect.entity.Role;
import com.agroconnect.entity.User;
import com.agroconnect.repository.OrderRepository;
import com.agroconnect.repository.ProductRepository;
import com.agroconnect.repository.UserRepository;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public OrderService(
            OrderRepository orderRepository,
            ProductRepository productRepository,
            UserRepository userRepository) {

        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    private User getUser(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found"));

        if (!user.isEnabled()) {
            throw new IllegalArgumentException(
                    "Your account is disabled");
        }

        return user;
    }

    private User getBuyer(String email) {

        User user = getUser(email);

        if (user.getRole() != Role.BUYER) {
            throw new AccessDeniedException(
                    "Only buyers can perform this action");
        }

        return user;
    }

    private User getFarmer(String email) {

        User user = getUser(email);

        if (user.getRole() != Role.FARMER) {
            throw new AccessDeniedException(
                    "Only farmers can perform this action");
        }

        return user;
    }

    @Transactional
    public OrderResponse placeOrder(
            OrderRequest request, String email) {

        User buyer = getBuyer(email);

        Product product = productRepository
                .findByIdForUpdate(request.getProductId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Product not found"));

        if (!"AVAILABLE".equalsIgnoreCase(product.getStatus())) {
            throw new IllegalArgumentException(
                    "This product is not available");
        }

        if (product.getFarmer().getId().equals(buyer.getId())) {
            throw new IllegalArgumentException(
                    "You cannot order your own product");
        }

        if (request.getQuantity() > product.getQuantity()) {
            throw new IllegalArgumentException(
                    "Requested quantity exceeds available stock");
        }

        BigDecimal totalAmount = BigDecimal.valueOf(
                product.getPricePerUnit())
                .multiply(BigDecimal.valueOf(request.getQuantity()));

        Order order = new Order();

        order.setBuyer(buyer);
        order.setFarmer(product.getFarmer());
        order.setProduct(product);
        order.setProductName(product.getProductName());
        order.setQuantity(request.getQuantity());
        order.setUnit(product.getUnit());
        order.setPricePerUnit(product.getPricePerUnit());
        order.setTotalAmount(totalAmount.doubleValue());
        order.setDeliveryAddress(request.getDeliveryAddress());
        order.setStatus(OrderStatus.PENDING);

        product.setQuantity(
                product.getQuantity() - request.getQuantity());

        if (product.getQuantity() == 0) {
            product.setStatus("OUT_OF_STOCK");
        }

        productRepository.save(product);

        return mapToResponse(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getMyOrders(String email) {

        User buyer = getBuyer(email);

        return orderRepository
                .findByBuyerIdOrderByCreatedAtDesc(buyer.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getReceivedOrders(String email) {

        User farmer = getFarmer(email);

        return orderRepository
                .findByFarmerIdOrderByCreatedAtDesc(farmer.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(
            Long orderId, String email) {

        User user = getUser(email);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Order not found"));

        boolean isBuyer =
                order.getBuyer().getId().equals(user.getId());

        boolean isFarmer =
                order.getFarmer().getId().equals(user.getId());

        if (!isBuyer && !isFarmer && user.getRole() != Role.ADMIN) {
            throw new AccessDeniedException(
                    "You are not authorized to view this order");
        }

        return mapToResponse(order);
    }

    // Admin: view all orders
    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrdersForAdmin() {

        return orderRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public OrderResponse updateOrderStatus(
            Long orderId,
            OrderStatus newStatus,
            String email) {

        if (newStatus == null) {
            throw new IllegalArgumentException(
                    "New order status is required");
        }

        User user = getUser(email);

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Order not found"));

        boolean isBuyer =
                order.getBuyer().getId().equals(user.getId());

        boolean isFarmer =
                order.getFarmer().getId().equals(user.getId());

        switch (newStatus) {
            case CANCELLED -> {
                if (!isBuyer) {
                    throw new AccessDeniedException(
                            "Only the buyer can cancel this order");
                }

                if (order.getStatus() != OrderStatus.PENDING) {
                    throw new IllegalArgumentException(
                            "Only pending orders can be cancelled");
                }

                restoreStock(order);
            }
            case REJECTED -> {
                if (!isFarmer) {
                    throw new AccessDeniedException(
                            "Only the farmer can reject this order");
                }

                if (order.getStatus() != OrderStatus.PENDING) {
                    throw new IllegalArgumentException(
                            "Only pending orders can be rejected");
                }

                restoreStock(order);
            }
            default -> {
                if (!isFarmer) {
                    throw new AccessDeniedException(
                            "Only farmers can update order status");
                }

                boolean validTransition =
                        (order.getStatus() == OrderStatus.PENDING
                                && newStatus == OrderStatus.CONFIRMED)
                        || (order.getStatus() == OrderStatus.CONFIRMED
                                && newStatus == OrderStatus.PROCESSING)
                        || (order.getStatus() == OrderStatus.PROCESSING
                                && newStatus == OrderStatus.SHIPPED)
                        || (order.getStatus() == OrderStatus.SHIPPED
                                && newStatus == OrderStatus.DELIVERED);

                if (!validTransition) {
                    throw new IllegalArgumentException(
                            "Invalid order status transition");
                }
            }
        }

        order.setStatus(newStatus);

        return mapToResponse(orderRepository.save(order));
    }

    private void restoreStock(Order order) {

        Product product = productRepository
                .findByIdForUpdate(order.getProduct().getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Product not found"));

        product.setQuantity(
                product.getQuantity() + order.getQuantity());

        if ("OUT_OF_STOCK".equals(product.getStatus())
                || "AVAILABLE".equals(product.getStatus())) {

            product.setStatus("AVAILABLE");
        }

        productRepository.save(product);
    }

    private OrderResponse mapToResponse(Order order) {

        return new OrderResponse(
                order.getId(),
                order.getProduct().getId(),
                order.getProductName(),
                order.getBuyer().getId(),
                order.getBuyer().getFullName(),
                order.getFarmer().getId(),
                order.getFarmer().getFullName(),
                order.getQuantity(),
                order.getUnit(),
                order.getPricePerUnit(),
                order.getTotalAmount(),
                order.getDeliveryAddress(),
                order.getStatus(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
