package com.bluemoon.service;

import com.bluemoon.dto.PageResponse;
import com.bluemoon.dto.ParkingCardLockRequest;
import com.bluemoon.dto.ParkingCardRequest;
import com.bluemoon.dto.ParkingCardResponse;
import com.bluemoon.entity.ParkingCardEntity;
import com.bluemoon.entity.VehicleEntity;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.ParkingCardRepository;
import com.bluemoon.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ParkingCardService {

    static final int DEFAULT_SIZE = 20;
    static final int MAX_SIZE = 100;

    private final ParkingCardRepository cardRepository;
    private final VehicleRepository vehicleRepository;

    @Transactional(readOnly = true)
    public PageResponse<ParkingCardResponse> list(ParkingCardEntity.Status status, Integer vehicleId,
                                                  int page, int size) {
        int safeSize = size <= 0 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        Page<ParkingCardEntity> result = cardRepository.search(
                status, vehicleId, PageRequest.of(Math.max(page, 0), safeSize));
        return new PageResponse<>(result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    /** Cư dân chỉ thấy thẻ của xe thuộc hộ mình. */
    @Transactional(readOnly = true)
    public PageResponse<ParkingCardResponse> listByHousehold(Integer householdId, ParkingCardEntity.Status status,
                                                             int page, int size) {
        int safeSize = size <= 0 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        Page<ParkingCardEntity> result = cardRepository.searchByHousehold(
                householdId, status, PageRequest.of(Math.max(page, 0), safeSize));
        return new PageResponse<>(result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public ParkingCardResponse get(Integer id) {
        return toResponse(findOrThrow(id));
    }

    /** Cấp thẻ cho xe đã có; mỗi xe chỉ có một thẻ ACTIVE. */
    @Transactional
    public ParkingCardResponse issue(ParkingCardRequest request) {
        VehicleEntity vehicle = vehicleRepository.findById(request.vehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phương tiện"));
        if (cardRepository.findFirstByVehicleIdAndStatus(vehicle.getId(), ParkingCardEntity.Status.ACTIVE).isPresent()) {
            throw new BusinessException("DUPLICATE_CODE", HttpStatus.CONFLICT,
                    "Xe đã có thẻ đang hoạt động");
        }
        return toResponse(issueFor(vehicle.getId(), request.note()), vehicle);
    }

    @Transactional
    public ParkingCardResponse lock(Integer id, ParkingCardLockRequest request) {
        ParkingCardEntity card = findOrThrow(id);
        if (card.getStatus() == ParkingCardEntity.Status.LOCKED) {
            throw new BusinessException("CARD_ALREADY_LOCKED", HttpStatus.CONFLICT, "Thẻ đã bị khóa");
        }
        if (card.getStatus() == ParkingCardEntity.Status.REPLACED) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "Thẻ đã được thay bằng thẻ khác");
        }
        card.setStatus(ParkingCardEntity.Status.LOCKED);
        String reason = request == null ? null : request.reason();
        card.setLockedReason(reason == null || reason.isBlank() ? null : reason.trim());
        return toResponse(cardRepository.save(card));
    }

    /** Cấp lại: tạo thẻ mới ACTIVE, thẻ cũ thành REPLACED; trả về thẻ mới. */
    @Transactional
    public ParkingCardResponse reissue(Integer id) {
        ParkingCardEntity old = findOrThrow(id);
        if (old.getStatus() == ParkingCardEntity.Status.REPLACED) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "Thẻ đã được thay bằng thẻ khác");
        }
        ParkingCardEntity fresh = issueFor(old.getVehicleId(), "Cấp lại thay thẻ " + old.getCardCode());
        old.setStatus(ParkingCardEntity.Status.REPLACED);
        old.setReplacedById(fresh.getId());
        cardRepository.save(old);
        return toResponse(fresh);
    }

    /** Tạo thẻ ACTIVE mới cho xe; mã thẻ PC-00001 sinh từ id sau khi lưu. Dùng cả khi duyệt đăng ký. */
    @Transactional
    public ParkingCardEntity issueFor(Integer vehicleId, String note) {
        ParkingCardEntity card = new ParkingCardEntity();
        card.setVehicleId(vehicleId);
        card.setStatus(ParkingCardEntity.Status.ACTIVE);
        card.setIssuedDate(LocalDate.now());
        card.setNote(note == null || note.isBlank() ? null : note.trim());
        card.setCardCode("T" + UUID.randomUUID().toString().replace("-", "").substring(0, 20));
        card = cardRepository.save(card);
        card.setCardCode(String.format("PC-%05d", card.getId()));
        return cardRepository.save(card);
    }

    private ParkingCardEntity findOrThrow(Integer id) {
        return cardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thẻ gửi xe"));
    }

    private ParkingCardResponse toResponse(ParkingCardEntity card) {
        return toResponse(card, vehicleRepository.findById(card.getVehicleId()).orElse(null));
    }

    private ParkingCardResponse toResponse(ParkingCardEntity c, VehicleEntity vehicle) {
        return new ParkingCardResponse(c.getId(), c.getVehicleId(),
                vehicle != null ? vehicle.getLicensePlate() : null,
                vehicle != null ? vehicle.getHouseholdId() : null,
                c.getCardCode(), c.getStatus().name(), c.getIssuedDate(),
                c.getLockedReason(), c.getReplacedById(), c.getNote());
    }
}
