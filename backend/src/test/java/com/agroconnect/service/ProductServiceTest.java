
package com.agroconnect.service;

import java.util.List;
import java.util.Map;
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

import com.agroconnect.dto.ProductRequest;
import com.agroconnect.dto.ProductResponse;
import com.agroconnect.entity.Product;
import com.agroconnect.entity.Role;
import com.agroconnect.entity.User;
import com.agroconnect.repository.ProductRepository;
import com.agroconnect.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProductImageStorageService productImageStorageService;

    @InjectMocks
    private ProductService productService;

    private User farmer;
    private User buyer;
    private Product product;
    private ProductRequest request;

    @BeforeEach
    void setUp() {

        farmer = new User();
        farmer.setId(1L);
        farmer.setFullName("Test Farmer");
        farmer.setEmail("farmer@test.com");
        farmer.setRole(Role.FARMER);
        farmer.setEnabled(true);

        buyer = new User();
        buyer.setId(2L);
        buyer.setFullName("Test Buyer");
        buyer.setEmail("buyer@test.com");
        buyer.setRole(Role.BUYER);
        buyer.setEnabled(true);

        product = new Product();
        product.setId(10L);
        product.setProductName("Fresh Tomatoes");
        product.setDescription("Fresh farm tomatoes");
        product.setCategory("Vegetables");
        product.setQuantity(100.0);
        product.setUnit("KG");
        product.setPricePerUnit(25.0);
        product.setLocation("Husnabad, Telangana");
        product.setStatus("AVAILABLE");
        product.setFarmer(farmer);

        request = new ProductRequest();
        request.setProductName("Fresh Tomatoes");
        request.setDescription("Fresh farm tomatoes");
        request.setCategory("Vegetables");
        request.setQuantity(100.0);
        request.setUnit("KG");
        request.setPricePerUnit(25.0);
        request.setLocation("Husnabad, Telangana");
    }

    @Test
    void createProductSuccessfully() {
        request.setAdditionalDetails(Map.of("Harvest date", "May 2025"));

        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(farmer));

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> {
                    Product saved = invocation.getArgument(0);
                    saved.setId(10L);
                    return saved;
                });

        ProductResponse response =
                productService.createProduct(request, "farmer@test.com");

        assertNotNull(response);
        assertEquals("Fresh Tomatoes", response.getProductName());
        assertEquals(
                Map.of("Harvest date", "May 2025"),
                response.getAdditionalDetails()
        );

        verify(productRepository).save(any(Product.class));
    }

    @Test
    void createProductRejectsDuplicateAdditionalDetailNames() {
        request.setAdditionalDetails(Map.of(
                "Harvest date", "May 2025",
                " harvest DATE ", "June 2025"
        ));
        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(farmer));

        assertThrows(
                IllegalArgumentException.class,
                () -> productService.createProduct(request, "farmer@test.com")
        );
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void buyerCannotCreateProduct() {

        when(userRepository.findByEmail("buyer@test.com"))
                .thenReturn(Optional.of(buyer));

        assertThrows(
        AccessDeniedException.class,
        () -> productService.createProduct(request, "buyer@test.com")
       );

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void getAvailableProductsSuccessfully() {

        when(productRepository.findByStatus("AVAILABLE"))
                .thenReturn(List.of(product));

        List<ProductResponse> responses =
                productService.getAvailableProducts();

        assertEquals(1, responses.size());
        assertEquals("Fresh Tomatoes", responses.get(0).getProductName());
    }

    @Test
    void productResponseContainsUrlsForSavedPhotos() {

        product.setImageFileNames(
                List.of("ce4d5071-23a5-44fd-9e10-6943e65a7012.png")
        );
        when(productRepository.findByStatus("AVAILABLE"))
                .thenReturn(List.of(product));

        List<ProductResponse> responses =
                productService.getAvailableProducts();

        assertEquals(
                "/api/products/10/images/ce4d5071-23a5-44fd-9e10-6943e65a7012.png",
                responses.get(0).getImageUrls().get(0)
        );
    }

    @Test
    void getMyProductsSuccessfully() {

        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(farmer));

        when(productRepository.findByFarmerId(1L))
                .thenReturn(List.of(product));

        List<ProductResponse> responses =
                productService.getMyProducts("farmer@test.com");

        assertEquals(1, responses.size());
        assertEquals("Fresh Tomatoes", responses.get(0).getProductName());
    }

    @Test
    void getProductByIdSuccessfully() {

        when(productRepository.findById(10L))
                .thenReturn(Optional.of(product));

        ProductResponse response =
                productService.getProductById(10L);

        assertNotNull(response);
        assertEquals("Fresh Tomatoes", response.getProductName());
    }

    @Test
    void getProductByIdFailsWhenProductDoesNotExist() {

        when(productRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> productService.getProductById(999L)
        );
    }

    @Test
    void updateProductSuccessfully() {

        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(farmer));

        when(productRepository.findById(10L))
                .thenReturn(Optional.of(product));

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        request.setProductName("Updated Tomatoes");
        request.setQuantity(80.0);

        ProductResponse response =
                productService.updateProduct(10L, request, "farmer@test.com");

        assertEquals("Updated Tomatoes", response.getProductName());
        assertEquals(80.0, response.getQuantity());

        verify(productRepository).save(product);
    }

    @Test
    void farmerCannotUpdateAnotherFarmersProduct() {

        User anotherFarmer = new User();
        anotherFarmer.setId(3L);
        anotherFarmer.setRole(Role.FARMER);

        product.setFarmer(anotherFarmer);

        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(farmer));

        when(productRepository.findById(10L))
                .thenReturn(Optional.of(product));

        assertThrows(
        AccessDeniedException.class,
        () -> productService.updateProduct(
                10L, request, "farmer@test.com")
        );

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void deleteProductSuccessfully() {

        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(farmer));

        when(productRepository.findById(10L))
                .thenReturn(Optional.of(product));

        productService.deleteProduct(10L, "farmer@test.com");

        verify(productRepository).delete(product);
    }

    @Test
    void farmerCannotDeleteAnotherFarmersProduct() {

        User anotherFarmer = new User();
        anotherFarmer.setId(3L);
        anotherFarmer.setRole(Role.FARMER);

        product.setFarmer(anotherFarmer);

        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(farmer));

        when(productRepository.findById(10L))
                .thenReturn(Optional.of(product));

        assertThrows(
        AccessDeniedException.class,
        () -> productService.deleteProduct(10L, "farmer@test.com")
);

        verify(productRepository, never()).delete(any(Product.class));
    }
}
