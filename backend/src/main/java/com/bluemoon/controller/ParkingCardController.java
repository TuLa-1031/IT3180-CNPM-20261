package com.bluemoon.controller;

import com.bluemoon.dto.PageResponse;
import com.bluemoon.dto.ParkingCardLockRequest;
import com.bluemoon.dto.ParkingCardRequest;
import com.bluemoon.dto.ParkingCardResponse;
import com.bluemoon.entity.ParkingCardEntity;
import com.bluemoon.service.ParkingCardService;
import com.bluemoon.service.ResidentScope;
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
@RequestMapping("/api/parking-cards")
public class ParkingCardController {

    private final ParkingCardService cardService;
    private final ResidentScope residentScope;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','ACCOUNTANT','RESIDENT')")
    public PageResponse<ParkingCardResponse> list(
            @RequestParam(required = false) ParkingCardEntity.Status status,
            @RequestParam(required = false) Integer vehicleId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication) {
        if (ResidentScope.isResident(authentication)) {
            Integer ownHousehold = residentScope.of(authentication.getName()).householdId();
            return cardService.listByHousehold(ownHousehold, status, page, size);
        }
        return cardService.list(status, vehicleId, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','ACCOUNTANT')")
    public ParkingCardResponse get(@PathVariable Integer id) {
        return cardService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ResponseEntity<ParkingCardResponse> issue(@Valid @RequestBody ParkingCardRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cardService.issue(request));
    }

    @PatchMapping("/{id}/lock")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ParkingCardResponse lock(@PathVariable Integer id,
                                    @Valid @RequestBody(required = false) ParkingCardLockRequest request) {
        return cardService.lock(id, request);
    }

    @PatchMapping("/{id}/reissue")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ParkingCardResponse reissue(@PathVariable Integer id) {
        return cardService.reissue(id);
    }
}
