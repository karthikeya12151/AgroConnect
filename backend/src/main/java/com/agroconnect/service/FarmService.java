
package com.agroconnect.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import com.agroconnect.dto.FarmRequest;
import com.agroconnect.dto.FarmResponse;
import com.agroconnect.entity.Farm;
import com.agroconnect.entity.Role;
import com.agroconnect.entity.User;
import com.agroconnect.repository.FarmRepository;
import com.agroconnect.repository.UserRepository;

@Service
public class FarmService {

    private final FarmRepository farmRepository;
    private final UserRepository userRepository;

    public FarmService(
            FarmRepository farmRepository,
            UserRepository userRepository) {

        this.farmRepository = farmRepository;
        this.userRepository = userRepository;
    }

    private User getFarmer(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found"
                ));

        if (user.getRole() != Role.FARMER) {
            throw new AccessDeniedException(
        "Only farmers can manage farms"
);
        }

        return user;
    }

    public FarmResponse createFarm(
            FarmRequest request,
            String email) {

        User farmer = getFarmer(email);

        Farm farm = new Farm();

        farm.setFarmName(request.getFarmName());
        farm.setLocation(request.getLocation());
        farm.setLandArea(request.getLandArea());
        farm.setSoilType(request.getSoilType());
        farm.setIrrigationType(request.getIrrigationType());
        farm.setFarmer(farmer);

        Farm savedFarm = farmRepository.save(farm);

        return mapToResponse(savedFarm);
    }

    @Transactional(readOnly = true)
    public List<FarmResponse> getMyFarms(String email) {

        User farmer = getFarmer(email);

        return farmRepository.findByFarmerId(farmer.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public FarmResponse getFarmById(
            Long farmId,
            String email) {

        User farmer = getFarmer(email);

        Farm farm = getOwnedFarm(farmId, farmer);

        return mapToResponse(farm);
    }

    public FarmResponse updateFarm(
            Long farmId,
            FarmRequest request,
            String email) {

        User farmer = getFarmer(email);

        Farm farm = getOwnedFarm(farmId, farmer);

        farm.setFarmName(request.getFarmName());
        farm.setLocation(request.getLocation());
        farm.setLandArea(request.getLandArea());
        farm.setSoilType(request.getSoilType());
        farm.setIrrigationType(request.getIrrigationType());

        Farm updatedFarm = farmRepository.save(farm);

        return mapToResponse(updatedFarm);
    }

    public void deleteFarm(Long farmId, String email) {

        User farmer = getFarmer(email);

        Farm farm = getOwnedFarm(farmId, farmer);

        farmRepository.delete(farm);
    }

    private Farm getOwnedFarm(Long farmId, User farmer) {

        Farm farm = farmRepository.findById(farmId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Farm not found"
                ));

        if (!farm.getFarmer().getId().equals(farmer.getId())) {
            throw new AccessDeniedException(
        "You are not authorized to access this farm"
);
        }

        return farm;
    }

    private FarmResponse mapToResponse(Farm farm) {

        return new FarmResponse(
                farm.getId(),
                farm.getFarmName(),
                farm.getLocation(),
                farm.getLandArea(),
                farm.getSoilType(),
                farm.getIrrigationType(),
                farm.getFarmer().getId(),
                farm.getCreatedAt()
        );
    }
}
