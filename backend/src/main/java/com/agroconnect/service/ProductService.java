
package com.agroconnect.service;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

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
    private final ProductImageStorageService productImageStorageService;

    public ProductService(
            ProductRepository productRepository,
            UserRepository userRepository,
            ProductImageStorageService productImageStorageService) {

        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.productImageStorageService = productImageStorageService;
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
        return createProduct(request, email, List.of());
    }

    @Transactional
    public ProductResponse createProduct(
            ProductRequest request,
            String email,
            List<MultipartFile> images) {

        User farmer = getFarmer(email);
        Product product = new Product();
        product.setProductName(request.getProductName());
        product.setDescription(request.getDescription());
        product.setCategory(request.getCategory());
        product.setQuantity(request.getQuantity());
        product.setUnit(request.getUnit());
        product.setPricePerUnit(request.getPricePerUnit());
        product.setLocation(request.getLocation());
        product.setAdditionalDetails(
                normalizeAdditionalDetails(request.getAdditionalDetails()));
        product.setFarmer(farmer);

        List<String> storedFileNames = images == null || images.isEmpty()
                ? List.of()
                : productImageStorageService.store(images);
        product.setImageFileNames(storedFileNames);

        try {
            Product savedProduct = productRepository.save(product);
            return mapToResponse(savedProduct);
        } catch (RuntimeException exception) {
            if (!storedFileNames.isEmpty()) {
                try {
                    productImageStorageService.deleteAll(storedFileNames);
                } catch (RuntimeException cleanupException) {
                    exception.addSuppressed(cleanupException);
                }
            }

            throw exception;
        }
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

    @Transactional(readOnly = true)
    public Resource getProductImage(Long productId, String fileName) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Product not found"));

        if (!product.getImageFileNames().contains(fileName)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Product photo not found");
        }

        return productImageStorageService.load(fileName);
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
        product.setAdditionalDetails(
                normalizeAdditionalDetails(request.getAdditionalDetails()));

        return mapToResponse(productRepository.save(product));
    }

    @Transactional
    public void deleteProduct(Long productId, String email) {

        User farmer = getFarmer(email);

        Product product = getOwnedProduct(productId, farmer);

        productRepository.delete(product);
        productImageStorageService.deleteAll(product.getImageFileNames());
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
        productImageStorageService.deleteAll(product.getImageFileNames());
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
        List<String> imageUrls = product.getImageFileNames().stream()
                .map(fileName -> "/api/products/" + product.getId()
                        + "/images/" + fileName)
                .toList();

        return new ProductResponse(
                product.getId(),
                product.getProductName(),
                product.getDescription(),
                product.getCategory(),
                product.getQuantity(),
                product.getUnit(),
                product.getPricePerUnit(),
                product.getLocation(),
                product.getAdditionalDetails(),
                imageUrls,
                product.getStatus(),
                product.getFarmer().getId(),
                product.getFarmer().getFullName(),
                product.getCreatedAt()
        );
    }

    private Map<String, String> normalizeAdditionalDetails(
            Map<String, String> additionalDetails) {
        if (additionalDetails == null) {
            throw new IllegalArgumentException(
                    "Additional details cannot be null");
        }

        Map<String, String> normalized = new LinkedHashMap<>();
        Set<String> normalizedNames = new HashSet<>();
        additionalDetails.forEach((name, value) -> {
            String trimmedName = name.trim();
            String normalizedName = trimmedName.toLowerCase(Locale.ROOT);
            if (!normalizedNames.add(normalizedName)) {
                throw new IllegalArgumentException(
                        "Additional detail names must be unique");
            }
            normalized.put(trimmedName, value.trim());
        });
        return normalized;
    }
}
