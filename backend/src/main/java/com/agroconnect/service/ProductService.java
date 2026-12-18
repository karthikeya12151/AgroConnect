
package com.agroconnect.service;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.agroconnect.dto.ProductRequest;
import com.agroconnect.dto.ProductResponse;
import com.agroconnect.entity.Product;
import com.agroconnect.entity.Role;
import com.agroconnect.entity.User;
import com.agroconnect.repository.ProductRepository;
import com.agroconnect.repository.UserRepository;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public ProductService(
            ProductRepository productRepository,
            UserRepository userRepository) {

        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    private User getFarmer(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found"));

        if (user.getRole() != Role.FARMER) {
            throw new AccessDeniedException(
                    "Only farmers can manage products");
        }

        return user;
    }

    @Transactional
    public ProductResponse createProduct(
            ProductRequest request, String email) {

        User farmer = getFarmer(email);

        Product product = new Product();

        product.setProductName(request.getProductName());
        product.setDescription(request.getDescription());
        product.setCategory(request.getCategory());
        product.setQuantity(request.getQuantity());
        product.setUnit(request.getUnit());
        product.setPricePerUnit(request.getPricePerUnit());
        product.setLocation(request.getLocation());
        product.setFarmer(farmer);

        Product savedProduct = productRepository.save(product);

        return mapToResponse(savedProduct);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getAvailableProducts() {

        return productRepository.findByStatus("AVAILABLE")
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> searchProducts(
            String location, String category) {

        return productRepository.findByStatus("AVAILABLE")
                .stream()
                .filter(product ->
                        location == null || location.isBlank()
                        || product.getLocation() != null
                        && product.getLocation()
                                .toLowerCase()
                                .contains(location.toLowerCase()))
                .filter(product ->
                        category == null || category.isBlank()
                        || product.getCategory() != null
                        && product.getCategory()
                                .equalsIgnoreCase(category))
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getMyProducts(String email) {

        User farmer = getFarmer(email);

        return productRepository.findByFarmerId(farmer.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long productId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Product not found"));

        return mapToResponse(product);
    }

    @Transactional
    public ProductResponse updateProduct(
            Long productId, ProductRequest request, String email) {

        User farmer = getFarmer(email);

        Product product = getOwnedProduct(productId, farmer);

        product.setProductName(request.getProductName());
        product.setDescription(request.getDescription());
        product.setCategory(request.getCategory());
        product.setQuantity(request.getQuantity());
        product.setUnit(request.getUnit());
        product.setPricePerUnit(request.getPricePerUnit());
        product.setLocation(request.getLocation());

        return mapToResponse(productRepository.save(product));
    }

    @Transactional
    public void deleteProduct(Long productId, String email) {

        User farmer = getFarmer(email);

        Product product = getOwnedProduct(productId, farmer);

        productRepository.delete(product);
    }

    // Admin: view all products
    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProductsForAdmin() {

        return productRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Admin: delete any product
    @Transactional
    public void adminDeleteProduct(Long productId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Product not found"));

        productRepository.delete(product);
    }

    private Product getOwnedProduct(Long productId, User farmer) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Product not found"));

        if (!product.getFarmer().getId().equals(farmer.getId())) {
            throw new AccessDeniedException(
                    "You are not authorized to manage this product");
        }

        return product;
    }

    private ProductResponse mapToResponse(Product product) {

        return new ProductResponse(
                product.getId(),
                product.getProductName(),
                product.getDescription(),
                product.getCategory(),
                product.getQuantity(),
                product.getUnit(),
                product.getPricePerUnit(),
                product.getLocation(),
                product.getStatus(),
                product.getFarmer().getId(),
                product.getFarmer().getFullName(),
                product.getCreatedAt()
        );
    }
}
