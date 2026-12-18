package com.agroconnect.dto;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {

    private Long id;

    private String productName;

    private String description;

    private String category;

    private Double quantity;

    private String unit;

    private Double pricePerUnit;

    private String location;

    private Map<String, String> additionalDetails;

    private List<String> imageUrls;

    private String status;

    private Long farmerId;

    private String farmerName;

    private LocalDateTime createdAt;
}