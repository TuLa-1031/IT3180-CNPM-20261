package com.bluemoon.controller;

import com.bluemoon.dto.PageResponse;
import com.bluemoon.dto.VehicleRegistrationRejectRequest;
import com.bluemoon.dto.VehicleRegistrationRequest;
import com.bluemoon.dto.VehicleRegistrationResponse;
import com.bluemoon.entity.VehicleRegistrationEntity;
import com.bluemoon.service.ResidentScope;
import com.bluemoon.service.VehicleRegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/vehicle-registrations")
public class VehicleRegistrationController {

    private final VehicleRegistrationService registrationService;
    private final ResidentScope residentScope;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','ACCOUNTANT','RESIDENT')")
    public PageResponse<VehicleRegistrationResponse> list(
            @RequestParam(required = false) VehicleRegistrationEntity.Status status,
            @RequestParam(required = false) Integer householdId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication) {
        if (ResidentScope.isResident(authentication)) {
            // Cư dân luôn bị khóa vào hộ của mình, bất kể householdId trên URL.
            Integer ownHousehold = residentScope.of(authentication.getName()).householdId();
            return registrationService.list(status, ownHousehold, page, size);
        }
        return registrationService.list(status, householdId, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','ACCOUNTANT')")
    public VehicleRegistrationResponse get(@PathVariable Integer id) {
        return registrationService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','RESIDENT')")
    public ResponseEntity<VehicleRegistrationResponse> create(
            @Valid @RequestBody VehicleRegistrationRequest request, Authentication authentication) {
        VehicleRegistrationRequest effective = request;
        if (ResidentScope.isResident(authentication)) {
            effective = new VehicleRegistrationRequest(
                    residentScope.of(authentication.getName()).householdId(),
                    request.licensePlate(), request.vehicleType(), request.brand(), request.ownerName());
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registrationService.create(effective, authentication.getName()));
    }

    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public VehicleRegistrationResponse approve(@PathVariable Integer id, Authentication authentication) {
        return registrationService.approve(id, authentication.getName());
    }

    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public VehicleRegistrationResponse reject(@PathVariable Integer id,
                                              @Valid @RequestBody VehicleRegistrationRejectRequest request,
                                              Authentication authentication) {
        return registrationService.reject(id, request, authentication.getName());
    }
}
