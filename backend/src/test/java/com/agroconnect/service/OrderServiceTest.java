
package com.agroconnect.service;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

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

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private OrderService orderService;

    private User buyer;
    private User farmer;
    private Product product;

    @BeforeEach
    void setUp() {

        buyer = new User();
        buyer.setId(2L);
        buyer.setFullName("Test Buyer");
        buyer.setEmail("buyer@test.com");
        buyer.setRole(Role.BUYER);
        buyer.setEnabled(true);

        farmer = new User();
        farmer.setId(1L);
        farmer.setFullName("Test Farmer");
        farmer.setEmail("farmer@test.com");
        farmer.setRole(Role.FARMER);
        farmer.setEnabled(true);

        product = new Product();
        product.setId(3L);
        product.setProductName("Test Onions");
        product.setQuantity(50.0);
        product.setUnit("KG");
        product.setPricePerUnit(30.0);
        product.setStatus("AVAILABLE");
        product.setFarmer(farmer);
    }

    @Test
    void placeOrderSuccessfully() {

        OrderRequest request = new OrderRequest();
        request.setProductId(3L);
        request.setQuantity(5.0);
        request.setDeliveryAddress("Warangal, Telangana");

        when(userRepository.findByEmail("buyer@test.com"))
                .thenReturn(Optional.of(buyer));

        when(productRepository.findByIdForUpdate(3L))
                .thenReturn(Optional.of(product));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> {
                    Order saved = invocation.getArgument(0);
                    saved.setId(100L);
                    return saved;
                });

        OrderResponse response =
                orderService.placeOrder(request, "buyer@test.com");

        assertNotNull(response);
        assertEquals(100L, response.getId());
        assertEquals(OrderStatus.PENDING, response.getStatus());
        assertEquals(150.0, response.getTotalAmount(), 0.001);
        assertEquals(45.0, product.getQuantity(), 0.001);

        verify(productRepository).save(product);
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    void placeOrderFailsWhenStockIsInsufficient() {

        OrderRequest request = new OrderRequest();
        request.setProductId(3L);
        request.setQuantity(60.0);
        request.setDeliveryAddress("Warangal, Telangana");

        when(userRepository.findByEmail("buyer@test.com"))
                .thenReturn(Optional.of(buyer));

        when(productRepository.findByIdForUpdate(3L))
                .thenReturn(Optional.of(product));

        assertThrows(
                IllegalArgumentException.class,
                () -> orderService.placeOrder(request, "buyer@test.com")
        );

        assertEquals(50.0, product.getQuantity(), 0.001);

        verify(orderRepository, never()).save(any(Order.class));
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void farmerCannotPlaceOrder() {

        OrderRequest request = new OrderRequest();
        request.setProductId(3L);
        request.setQuantity(5.0);
        request.setDeliveryAddress("Warangal, Telangana");

        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(farmer));

        assertThrows(
                AccessDeniedException.class,
                () -> orderService.placeOrder(request, "farmer@test.com")
        );

        verify(productRepository, never()).findByIdForUpdate(any());
        verify(orderRepository, never()).save(any(Order.class));
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void buyerCanCancelPendingOrderAndStockIsRestored() {

        product.setQuantity(42.0);
        product.setStatus("OUT_OF_STOCK");

        Order order = new Order();
        order.setId(10L);
        order.setBuyer(buyer);
        order.setFarmer(farmer);
        order.setProduct(product);
        order.setProductName("Test Onions");
        order.setQuantity(8.0);
        order.setUnit("KG");
        order.setPricePerUnit(30.0);
        order.setTotalAmount(240.0);
        order.setDeliveryAddress("Warangal, Telangana");
        order.setStatus(OrderStatus.PENDING);

        when(userRepository.findByEmail("buyer@test.com"))
                .thenReturn(Optional.of(buyer));

        when(orderRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(order));

        when(productRepository.findByIdForUpdate(3L))
                .thenReturn(Optional.of(product));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse response = orderService.updateOrderStatus(
                10L,
                OrderStatus.CANCELLED,
                "buyer@test.com"
        );

        assertEquals(OrderStatus.CANCELLED, response.getStatus());
        assertEquals(50.0, product.getQuantity(), 0.001);
        assertEquals("AVAILABLE", product.getStatus());

        verify(productRepository).save(product);
        verify(orderRepository).save(order);
    }
    @Test
void farmerCanRejectPendingOrderAndStockIsRestored() {

    product.setQuantity(42.0);
    product.setStatus("AVAILABLE");

    Order order = new Order();
    order.setId(20L);
    order.setBuyer(buyer);
    order.setFarmer(farmer);
    order.setProduct(product);
    order.setProductName("Test Onions");
    order.setQuantity(8.0);
    order.setUnit("KG");
    order.setPricePerUnit(30.0);
    order.setTotalAmount(240.0);
    order.setDeliveryAddress("Warangal, Telangana");
    order.setStatus(OrderStatus.PENDING);

    when(userRepository.findByEmail("farmer@test.com"))
            .thenReturn(Optional.of(farmer));

    when(orderRepository.findByIdForUpdate(20L))
            .thenReturn(Optional.of(order));

    when(productRepository.findByIdForUpdate(3L))
            .thenReturn(Optional.of(product));

    when(orderRepository.save(any(Order.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

    OrderResponse response = orderService.updateOrderStatus(
            20L,
            OrderStatus.REJECTED,
            "farmer@test.com"
    );

    assertEquals(OrderStatus.REJECTED, response.getStatus());
    assertEquals(50.0, product.getQuantity(), 0.001);
    assertEquals("AVAILABLE", product.getStatus());

    verify(productRepository).save(product);
    verify(orderRepository).save(order);
}
    @Test
    void buyerCannotUpdateOrderToConfirmed() {

        Order order = new Order();
        order.setId(10L);
        order.setBuyer(buyer);
        order.setFarmer(farmer);
        order.setProduct(product);
        order.setProductName("Test Onions");
        order.setQuantity(5.0);
        order.setUnit("KG");
        order.setPricePerUnit(30.0);
        order.setTotalAmount(150.0);
        order.setDeliveryAddress("Warangal, Telangana");
        order.setStatus(OrderStatus.PENDING);

        when(userRepository.findByEmail("buyer@test.com"))
                .thenReturn(Optional.of(buyer));

        when(orderRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(order));

        assertThrows(
                AccessDeniedException.class,
                () -> orderService.updateOrderStatus(
                        10L,
                        OrderStatus.CONFIRMED,
                        "buyer@test.com"
                )
        );

        assertEquals(OrderStatus.PENDING, order.getStatus());

        verify(orderRepository, never()).save(any(Order.class));
    }
    @Test
void farmerCannotSkipOrderStatusTransitions() {

    Order order = new Order();
    order.setId(30L);
    order.setBuyer(buyer);
    order.setFarmer(farmer);
    order.setProduct(product);
    order.setProductName("Test Onions");
    order.setQuantity(5.0);
    order.setUnit("KG");
    order.setPricePerUnit(30.0);
    order.setTotalAmount(150.0);
    order.setDeliveryAddress("Warangal, Telangana");
    order.setStatus(OrderStatus.PENDING);

    when(userRepository.findByEmail("farmer@test.com"))
            .thenReturn(Optional.of(farmer));

    when(orderRepository.findByIdForUpdate(30L))
            .thenReturn(Optional.of(order));

    assertThrows(
            IllegalArgumentException.class,
            () -> orderService.updateOrderStatus(
                    30L,
                    OrderStatus.DELIVERED,
                    "farmer@test.com"
            )
    );

    assertEquals(OrderStatus.PENDING, order.getStatus());

    verify(orderRepository, never()).save(any(Order.class));
    verify(productRepository, never()).save(any(Product.class));
}
@Test
void disabledBuyerCannotPlaceOrder() {

    buyer.setEnabled(false);

    OrderRequest request = new OrderRequest();
    request.setProductId(3L);
    request.setQuantity(5.0);
    request.setDeliveryAddress("Warangal, Telangana");

    when(userRepository.findByEmail("buyer@test.com"))
            .thenReturn(Optional.of(buyer));

    assertThrows(
            IllegalArgumentException.class,
            () -> orderService.placeOrder(request, "buyer@test.com")
    );

    verify(productRepository, never()).findByIdForUpdate(any());
    verify(orderRepository, never()).save(any(Order.class));
    verify(productRepository, never()).save(any(Product.class));
}
@Test
void disabledFarmerCannotUpdateOrderStatus() {

    farmer.setEnabled(false);

    Order order = new Order();
    order.setId(40L);
    order.setBuyer(buyer);
    order.setFarmer(farmer);
    order.setProduct(product);
    order.setProductName("Test Onions");
    order.setQuantity(5.0);
    order.setUnit("KG");
    order.setPricePerUnit(30.0);
    order.setTotalAmount(150.0);
    order.setDeliveryAddress("Warangal, Telangana");
    order.setStatus(OrderStatus.PENDING);

    when(userRepository.findByEmail("farmer@test.com"))
            .thenReturn(Optional.of(farmer));

    assertThrows(
            IllegalArgumentException.class,
            () -> orderService.updateOrderStatus(
                    40L,
                    OrderStatus.CONFIRMED,
                    "farmer@test.com"
            )
    );

    verify(orderRepository, never()).findByIdForUpdate(any());
    verify(orderRepository, never()).save(any(Order.class));
}
@Test
void farmerCannotRejectAnotherFarmersOrder() {

    // Create another farmer
    User anotherFarmer = new User();
    anotherFarmer.setId(4L);
    anotherFarmer.setFullName("Another Farmer");
    anotherFarmer.setEmail("another@test.com");
    anotherFarmer.setRole(Role.FARMER);
    anotherFarmer.setEnabled(true);

    // Create an order belonging to another farmer
    Order order = new Order();
    order.setId(50L);
    order.setBuyer(buyer);
    order.setFarmer(anotherFarmer);
    order.setProduct(product);
    order.setProductName("Test Onions");
    order.setQuantity(5.0);
    order.setUnit("KG");
    order.setPricePerUnit(30.0);
    order.setTotalAmount(150.0);
    order.setDeliveryAddress("Warangal, Telangana");
    order.setStatus(OrderStatus.PENDING);

    // Logged-in user is the original farmer
    when(userRepository.findByEmail("farmer@test.com"))
            .thenReturn(Optional.of(farmer));

    when(orderRepository.findByIdForUpdate(50L))
            .thenReturn(Optional.of(order));

    assertThrows(
            AccessDeniedException.class,
            () -> orderService.updateOrderStatus(
                    50L,
                    OrderStatus.REJECTED,
                    "farmer@test.com"
            )
    );

    // Verify order remains unchanged
    assertEquals(OrderStatus.PENDING, order.getStatus());

    // Verify stock is not modified
    assertEquals(50.0, product.getQuantity(), 0.001);

    verify(productRepository, never()).findByIdForUpdate(any());
    verify(productRepository, never()).save(any(Product.class));
    verify(orderRepository, never()).save(any(Order.class));
}
}
