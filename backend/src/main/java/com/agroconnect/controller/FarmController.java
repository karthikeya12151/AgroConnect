
package com.agroconnect.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import com.agroconnect.dto.FarmRequest;
import com.agroconnect.dto.FarmResponse;
import com.agroconnect.service.FarmService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/farms")
@Validated
@PreAuthorize("hasRole('FARMER')")
public class FarmController {

    private final FarmService farmService;

    public FarmController(FarmService farmService) {
        this.farmService = farmService;
    }

    @PostMapping
    public ResponseEntity<FarmResponse> createFarm(
            @Valid @RequestBody FarmRequest request,
            Principal principal) {

        FarmResponse response = farmService.createFarm(
                request,
                principal.getName()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<FarmResponse>> getMyFarms(
            Principal principal) {

        return ResponseEntity.ok(
                farmService.getMyFarms(principal.getName())
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<FarmResponse> getFarmById(
            @PathVariable Long id,
            Principal principal) {

        return ResponseEntity.ok(
                farmService.getFarmById(id, principal.getName())
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<FarmResponse> updateFarm(
            @PathVariable Long id,
            @Valid @RequestBody FarmRequest request,
            Principal principal) {

        return ResponseEntity.ok(
                farmService.updateFarm(
                        id,
                        request,
                        principal.getName()
                )
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFarm(
            @PathVariable Long id,
            Principal principal) {

        farmService.deleteFarm(id, principal.getName());

        return ResponseEntity.noContent().build();
    }
}
