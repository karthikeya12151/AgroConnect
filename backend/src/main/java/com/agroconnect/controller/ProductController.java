
package com.agroconnect.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.agroconnect.dto.ProductRequest;
import com.agroconnect.dto.ProductResponse;
import com.agroconnect.service.ProductService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // View all available products
    @GetMapping
    public List<ProductResponse> getAvailableProducts() {
        return productService.getAvailableProducts();
    }

    // Search products by location and category
    @GetMapping("/search")
    public List<ProductResponse> searchProducts(
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String category) {

        return productService.searchProducts(location, category);
    }

    // View a single product
    @GetMapping("/{id}")
    public ProductResponse getProductById(@PathVariable Long id) {
        return productService.getProductById(id);
    }

    @GetMapping("/{id}/images/{fileName}")
    public ResponseEntity<Resource> getProductImage(
            @PathVariable Long id,
            @PathVariable String fileName) {
        Resource image = productService.getProductImage(id, fileName);
        MediaType mediaType = MediaTypeFactory.getMediaType(image)
                .orElse(MediaType.APPLICATION_OCTET_STREAM);

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header("X-Content-Type-Options", "nosniff")
                .body(image);
    }

    // View products belonging to logged-in farmer
    @GetMapping("/my-products")
    @PreAuthorize("hasRole('FARMER')")
    public List<ProductResponse> getMyProducts(Principal principal) {
        return productService.getMyProducts(principal.getName());
    }

    // Create product
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('FARMER')")
    public ProductResponse createProduct(
            @Valid @RequestBody ProductRequest request,
            Principal principal) {

        return productService.createProduct(
                request, principal.getName());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('FARMER')")
    public ProductResponse createProduct(
            @Valid @RequestPart("product") ProductRequest request,
            @RequestPart(value = "images", required = false)
            List<MultipartFile> images,
            Principal principal) {

        return productService.createProduct(
                request, principal.getName(), images);
    }

    // Update product
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('FARMER')")
    public ProductResponse updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request,
            Principal principal) {

        return productService.updateProduct(
                id, request, principal.getName());
    }

    // Delete own product
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('FARMER')")
    public void deleteProduct(
            @PathVariable Long id,
            Principal principal) {

        productService.deleteProduct(id, principal.getName());
    }
}
