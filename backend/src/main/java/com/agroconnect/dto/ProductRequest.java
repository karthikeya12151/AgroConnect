package com.agroconnect.dto;

import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ProductRequest {

    @NotBlank(message = "Product name is required")
    @Size(max = 100)
    private String productName;

    @Size(max = 500)
    private String description;

    @NotBlank(message = "Category is required")
    @Size(max = 100)
    private String category;

    @NotNull(message = "Quantity is required")
    @DecimalMin(value = "0.01", message = "Quantity must be greater than zero")
    private Double quantity;

    @NotBlank(message = "Unit is required")
    @Size(max = 20)
    private String unit;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than zero")
    private Double pricePerUnit;

    @NotBlank(message = "Location is required")
    @Size(max = 150)
    private String location;

    @NotNull
    @Size(max = 10, message = "Add no more than 10 custom details")
    private Map<
            @NotBlank @Size(max = 60) String,
            @NotBlank @Size(max = 300) String
            > additionalDetails = new LinkedHashMap<>();
}