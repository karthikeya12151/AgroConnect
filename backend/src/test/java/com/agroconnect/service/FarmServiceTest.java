
package com.agroconnect.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.agroconnect.dto.FarmRequest;
import com.agroconnect.dto.FarmResponse;
import com.agroconnect.entity.Farm;
import com.agroconnect.entity.Role;
import com.agroconnect.entity.User;
import com.agroconnect.repository.FarmRepository;
import com.agroconnect.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class FarmServiceTest {

    @Mock
    private FarmRepository farmRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private FarmService farmService;

    private User farmer;
    private User anotherFarmer;
    private User buyer;
    private Farm farm;
    private FarmRequest request;

    @BeforeEach
    void setUp() {
        farmer = new User();
        farmer.setId(1L);
        farmer.setFullName("Test Farmer");
        farmer.setEmail("farmer@test.com");
        farmer.setRole(Role.FARMER);

        anotherFarmer = new User();
        anotherFarmer.setId(2L);
        anotherFarmer.setEmail("another@test.com");
        anotherFarmer.setRole(Role.FARMER);

        buyer = new User();
        buyer.setId(3L);
        buyer.setEmail("buyer@test.com");
        buyer.setRole(Role.BUYER);

        farm = new Farm();
        farm.setId(1L);
        farm.setFarmName("Green Valley Farm");
        farm.setLocation("Warangal");
        farm.setLandArea(5.0);
        farm.setSoilType("Black Soil");
        farm.setIrrigationType("Drip");
        farm.setFarmer(farmer);
        farm.setCreatedAt(LocalDateTime.now());

        request = new FarmRequest();
        request.setFarmName("Green Valley Farm");
        request.setLocation("Warangal");
        request.setLandArea(5.0);
        request.setSoilType("Black Soil");
        request.setIrrigationType("Drip");
    }

    @Test
    void createFarmSuccessfully() {
        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(farmer));
        when(farmRepository.save(any(Farm.class)))
                .thenReturn(farm);

        FarmResponse response =
                farmService.createFarm(request, "farmer@test.com");

        assertEquals("Green Valley Farm", response.getFarmName());
        assertEquals("Warangal", response.getLocation());
        assertEquals(5.0, response.getLandArea());
        assertEquals(1L, response.getFarmerId());

        verify(farmRepository).save(any(Farm.class));
    }

    @Test
    void buyerCannotCreateFarm() {
        when(userRepository.findByEmail("buyer@test.com"))
                .thenReturn(Optional.of(buyer));

        assertThrows(AccessDeniedException.class,
                () -> farmService.createFarm(request, "buyer@test.com"));

        verify(farmRepository, never()).save(any(Farm.class));
    }

    @Test
    void getMyFarmsSuccessfully() {
        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(farmer));
        when(farmRepository.findByFarmerId(1L))
                .thenReturn(List.of(farm));

        List<FarmResponse> responses =
                farmService.getMyFarms("farmer@test.com");

        assertEquals(1, responses.size());
        assertEquals("Green Valley Farm",
                responses.get(0).getFarmName());
    }

    @Test
    void getMyFarmsReturnsEmptyList() {
        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(farmer));
        when(farmRepository.findByFarmerId(1L))
                .thenReturn(List.of());

        List<FarmResponse> responses =
                farmService.getMyFarms("farmer@test.com");

        assertTrue(responses.isEmpty());
    }

    @Test
    void getFarmByIdSuccessfully() {
        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(farmer));
        when(farmRepository.findById(1L))
                .thenReturn(Optional.of(farm));

        FarmResponse response =
                farmService.getFarmById(1L, "farmer@test.com");

        assertEquals(1L, response.getId());
        assertEquals("Green Valley Farm", response.getFarmName());
    }

    @Test
    void getFarmByIdFailsWhenFarmDoesNotExist() {
        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(farmer));
        when(farmRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> farmService.getFarmById(99L, "farmer@test.com"));
    }

    @Test
    void farmerCannotAccessAnotherFarmersFarm() {
        farm.setFarmer(anotherFarmer);

        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(farmer));
        when(farmRepository.findById(1L))
                .thenReturn(Optional.of(farm));

        assertThrows(AccessDeniedException.class,
                () -> farmService.getFarmById(1L, "farmer@test.com"));
    }

    @Test
    void updateFarmSuccessfully() {
        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(farmer));
        when(farmRepository.findById(1L))
                .thenReturn(Optional.of(farm));
        when(farmRepository.save(any(Farm.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        request.setFarmName("Updated Farm");
        request.setLocation("Hyderabad");

        FarmResponse response =
                farmService.updateFarm(1L, request, "farmer@test.com");

        assertEquals("Updated Farm", response.getFarmName());
        assertEquals("Hyderabad", response.getLocation());

        verify(farmRepository).save(farm);
    }

    @Test
    void deleteFarmSuccessfully() {
        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(farmer));
        when(farmRepository.findById(1L))
                .thenReturn(Optional.of(farm));

        farmService.deleteFarm(1L, "farmer@test.com");

        verify(farmRepository).delete(farm);
    }

    @Test
    void farmerCannotDeleteAnotherFarmersFarm() {
        farm.setFarmer(anotherFarmer);

        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(farmer));
        when(farmRepository.findById(1L))
                .thenReturn(Optional.of(farm));

        assertThrows(AccessDeniedException.class,
                () -> farmService.deleteFarm(1L, "farmer@test.com"));

        verify(farmRepository, never()).delete(any(Farm.class));
    }
}
