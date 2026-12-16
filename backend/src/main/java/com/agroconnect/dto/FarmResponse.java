
package com.agroconnect.dto;

import java.time.LocalDateTime;

public class FarmResponse {

    private final Long id;
    private final String farmName;
    private final String location;
    private final Double landArea;
    private final String soilType;
    private final String irrigationType;
    private final Long farmerId;
    private final LocalDateTime createdAt;

    public FarmResponse(
            Long id,
            String farmName,
            String location,
            Double landArea,
            String soilType,
            String irrigationType,
            Long farmerId,
            LocalDateTime createdAt) {

        this.id = id;
        this.farmName = farmName;
        this.location = location;
        this.landArea = landArea;
        this.soilType = soilType;
        this.irrigationType = irrigationType;
        this.farmerId = farmerId;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getFarmName() {
        return farmName;
    }

    public String getLocation() {
        return location;
    }

    public Double getLandArea() {
        return landArea;
    }

    public String getSoilType() {
        return soilType;
    }

    public String getIrrigationType() {
        return irrigationType;
    }

    public Long getFarmerId() {
        return farmerId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
