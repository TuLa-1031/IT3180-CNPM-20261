package com.bluemoon.service;

import com.bluemoon.dto.ErrorResponse;
import com.bluemoon.dto.PageResponse;
import com.bluemoon.dto.utility.UtilityBillRequest;
import com.bluemoon.dto.utility.UtilityBillResponse;
import com.bluemoon.entity.HouseholdEntity;
import com.bluemoon.entity.UtilityBillEntity;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.HouseholdRepository;
import com.bluemoon.repository.ResidentRepository;
import com.bluemoon.repository.UserRepository;
import com.bluemoon.repository.UtilityBillRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UtilityBillService {

    private static final String PAID = "PAID";

    private final UtilityBillRepository utilityBillRepository;
    private final HouseholdRepository householdRepository;
    private final UserRepository userRepository;
    private final ResidentRepository residentRepository;

    @Transactional(readOnly = true)
    public PageResponse<UtilityBillResponse> findAll(Integer householdId, Integer month, Integer year, String status,
                                                      String username, int page, int size) {
        Integer ownHouseholdId = residentHouseholdId(username);
        if (ownHouseholdId != null) {
            if (householdId != null && !ownHouseholdId.equals(householdId)) {
                throw new ResourceNotFoundException("Không tìm thấy hóa đơn của hộ gia đình khác");
            }
            householdId = ownHouseholdId;
        }
        List<UtilityBillEntity> bills = utilityBillRepository.search(householdId, month, year, normalize(status));
        Map<Integer, HouseholdEntity> households = householdRepository.findAll().stream()
                .collect(Collectors.toMap(HouseholdEntity::getId, Function.identity()));
        List<UtilityBillResponse> all = bills.stream().map(bill -> toResponse(bill, households)).toList();
        return PageResponse.slice(all, page, size);
    }

    @Transactional(readOnly = true)
    public UtilityBillResponse findById(Integer id, String username) {
        UtilityBillEntity entity = findEntity(id);
        Integer ownHouseholdId = residentHouseholdId(username);
        if (ownHouseholdId != null && !ownHouseholdId.equals(entity.getHouseholdId())) {
            throw new ResourceNotFoundException("Không tìm thấy hóa đơn với id = " + id);
        }
        return toResponse(entity);
    }

    /** null nếu không phải cư dân; ngược lại là household_id gắn với tài khoản. */
    private Integer residentHouseholdId(String username) {
        if (username == null) return null;
        var user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản " + username));
        if (!"RESIDENT".equals(user.getRole())) return null;
        if (user.getResidentId() == null) {
            throw new ResourceNotFoundException("Tài khoản cư dân chưa được liên kết với nhân khẩu");
        }
        return residentRepository.findById(user.getResidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhân khẩu"))
                .getHouseholdId();
    }

    @Transactional
    public UtilityBillResponse create(UtilityBillRequest request) {
        ensureHouseholdExists(request.householdId());
        ensurePeriodUnique(request.householdId(), request.serviceType(), request.billingMonth(),
                request.billingYear(), null);

        UtilityBillEntity entity = new UtilityBillEntity();
        applyRequest(entity, request);
        entity.setPaymentStatus("UNPAID");
        return toResponse(utilityBillRepository.save(entity));
    }

    @Transactional
    public UtilityBillResponse update(Integer id, UtilityBillRequest request) {
        UtilityBillEntity entity = findEntity(id);
        ensureHouseholdExists(request.householdId());
        ensurePeriodUnique(request.householdId(), request.serviceType(), request.billingMonth(),
                request.billingYear(), id);
        applyRequest(entity, request);
        return toResponse(utilityBillRepository.save(entity));
    }

    @Transactional
    public void delete(Integer id) {
        utilityBillRepository.delete(findEntity(id));
    }

    /** Ghi nhận đã thu hộ: idempotent, thu lại lần nữa không đổi dữ liệu. */
    @Transactional
    public UtilityBillResponse pay(Integer id) {
        UtilityBillEntity entity = findEntity(id);
        if (!PAID.equals(entity.getPaymentStatus())) {
            entity.setPaymentStatus(PAID);
            entity.setPaidAt(LocalDateTime.now());
            entity = utilityBillRepository.save(entity);
        }
        return toResponse(entity);
    }

    private void ensureHouseholdExists(Integer householdId) {
        if (!householdRepository.existsById(householdId)) {
            throw new ResourceNotFoundException("Không tìm thấy hộ gia đình với id = " + householdId);
        }
    }

    private void ensurePeriodUnique(Integer householdId, String serviceType, Integer month, Integer year,
                                    Integer excludeId) {
        boolean duplicated = excludeId == null
                ? utilityBillRepository.existsByHouseholdIdAndServiceTypeAndBillingMonthAndBillingYear(
                        householdId, serviceType, month, year)
                : utilityBillRepository.search(householdId, month, year, null).stream()
                        .anyMatch(bill -> !bill.getId().equals(excludeId)
                                && serviceType.equals(bill.getServiceType()));
        if (duplicated) {
            throw new BusinessException("DUPLICATE_CODE", HttpStatus.CONFLICT,
                    "Hóa đơn dịch vụ này đã tồn tại trong kỳ",
                    List.of(new ErrorResponse.FieldError("billingMonth", "đã có hóa đơn")));
        }
    }

    private void applyRequest(UtilityBillEntity entity, UtilityBillRequest request) {
        entity.setHouseholdId(request.householdId());
        entity.setFeeId(request.feeId());
        entity.setServiceType(request.serviceType().trim());
        entity.setBillingMonth(request.billingMonth());
        entity.setBillingYear(request.billingYear());
        entity.setPreviousIndex(request.previousIndex());
        entity.setCurrentIndex(request.currentIndex());
        entity.setUsageAmount(Math.max(0, request.currentIndex() - request.previousIndex()));
        entity.setTotalAmount(request.totalAmount());
        entity.setProviderName(normalize(request.providerName()));
        entity.setNote(normalize(request.note()));
    }

    private UtilityBillEntity findEntity(Integer id) {
        return utilityBillRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hóa đơn với id = " + id));
    }

    private UtilityBillResponse toResponse(UtilityBillEntity entity) {
        return toResponse(entity, householdRepository.findAll().stream()
                .collect(Collectors.toMap(HouseholdEntity::getId, Function.identity())));
    }

    private UtilityBillResponse toResponse(UtilityBillEntity entity, Map<Integer, HouseholdEntity> households) {
        HouseholdEntity household = households.get(entity.getHouseholdId());
        return new UtilityBillResponse(
                entity.getId(),
                entity.getHouseholdId(),
                household == null ? null : household.getHouseholdCode(),
                entity.getFeeId(),
                entity.getServiceType(),
                entity.getBillingMonth(),
                entity.getBillingYear(),
                entity.getPreviousIndex(),
                entity.getCurrentIndex(),
                entity.getUsageAmount(),
                entity.getTotalAmount(),
                entity.getProviderName(),
                entity.getPaymentStatus(),
                entity.getPaidAt(),
                entity.getNote(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
