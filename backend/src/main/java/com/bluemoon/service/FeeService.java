package com.bluemoon.service;

import com.bluemoon.dto.fee.FeeDebtResponse;
import com.bluemoon.dto.fee.FeeRequest;
import com.bluemoon.dto.fee.FeeResponse;
import com.bluemoon.dto.payment.PaymentResponse;
import com.bluemoon.dto.ErrorResponse;
import com.bluemoon.dto.PageResponse;
import com.bluemoon.entity.FeeEntity;
import com.bluemoon.entity.HouseholdEntity;
import com.bluemoon.entity.PaymentEntity;
import com.bluemoon.entity.UserEntity;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.FeeRepository;
import com.bluemoon.repository.HouseholdRepository;
import com.bluemoon.repository.PaymentRepository;
import com.bluemoon.repository.UserRepository;
import com.bluemoon.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FeeService {

    private static final String ACTIVE_HOUSEHOLD = "ACTIVE";
    private static final String OPEN = "OPEN";
    private static final String CLOSED = "CLOSED";

    private final FeeRepository feeRepository;
    private final PaymentRepository paymentRepository;
    private final HouseholdRepository householdRepository;
    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public PageResponse<FeeResponse> findAll(String status, Integer year, Integer month, int page, int size) {
        List<FeeResponse> all = feeRepository.search(normalize(status), year, month).stream()
                .map(this::toResponse)
                .toList();
        return PageResponse.slice(all, page, size);
    }

    @Transactional(readOnly = true)
    public FeeResponse findById(Integer id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public FeeResponse create(FeeRequest request, String username) {
        String feeCode = request.feeCode().trim();
        if (feeRepository.existsByFeeCode(feeCode)) {
            throw new BusinessException("DUPLICATE_CODE", HttpStatus.CONFLICT,
                    "Mã khoản thu đã tồn tại",
                    List.of(new ErrorResponse.FieldError("feeCode", "đã tồn tại")));
        }
        FeeEntity entity = new FeeEntity();
        applyRequest(entity, request);
        entity.setCreatedBy(findUser(username).getId());
        return toResponse(feeRepository.save(entity));
    }

    @Transactional
    public FeeResponse update(Integer id, FeeRequest request) {
        FeeEntity entity = findEntity(id);
        String feeCode = request.feeCode().trim();
        if (feeRepository.existsByFeeCode(feeCode) && !feeCode.equals(entity.getFeeCode())) {
            throw new BusinessException("DUPLICATE_CODE", HttpStatus.CONFLICT,
                    "Mã khoản thu đã tồn tại",
                    List.of(new ErrorResponse.FieldError("feeCode", "đã tồn tại")));
        }
        applyRequest(entity, request);
        return toResponse(feeRepository.save(entity));
    }

    @Transactional
    public void delete(Integer id) {
        FeeEntity entity = findEntity(id);
        if (paymentRepository.existsByFeeId(id)) {
            throw new BusinessException("FEE_IN_USE", HttpStatus.CONFLICT,
                    "Khoản thu đã có hóa đơn, không thể xóa; hãy đóng khoản thu");
        }
        feeRepository.delete(entity);
    }

    /** Sinh hóa đơn cho mọi hộ đang ở, bỏ qua hộ đã có hóa đơn của khoản thu này. */
    @Transactional
    public List<PaymentResponse> generate(Integer id, String username) {
        FeeEntity fee = findEntity(id);
        if (CLOSED.equals(fee.getStatus())) {
            throw new BusinessException("FEE_CLOSED", HttpStatus.CONFLICT,
                    "Khoản thu đã đóng, không thể sinh hóa đơn");
        }
        findUser(username);

        List<HouseholdEntity> households = householdRepository.search(null, ACTIVE_HOUSEHOLD);
        Set<Integer> existing = new HashSet<>();
        paymentRepository.findByFeeId(id).forEach(p -> existing.add(p.getHouseholdId()));

        List<PaymentEntity> created = new ArrayList<>();
        for (HouseholdEntity household : households) {
            if (existing.contains(household.getId())) {
                continue;
            }
            PaymentEntity payment = new PaymentEntity();
            payment.setHouseholdId(household.getId());
            payment.setFeeId(id);
            payment.setAmountDue(calculateAmount(fee, household));
            payment.setAmountPaid(BigDecimal.ZERO);
            payment.setStatus("UNPAID");
            payment.setNote("Sinh tự động từ khoản thu " + fee.getFeeCode());
            created.add(paymentRepository.save(payment));
        }

        Map<Integer, HouseholdEntity> householdsById = households.stream()
                .collect(Collectors.toMap(HouseholdEntity::getId, Function.identity()));
        Map<Integer, FeeEntity> feesById = Map.of(id, fee);
        return created.stream()
                .map(payment -> toResponse(payment, householdsById, feesById))
                .toList();
    }

    @Transactional
    public FeeResponse close(Integer id) {
        FeeEntity entity = findEntity(id);
        if (CLOSED.equals(entity.getStatus())) {
            throw new BusinessException("FEE_CLOSED", HttpStatus.CONFLICT,
                    "Khoản thu đã đóng trước đó");
        }
        entity.setStatus(CLOSED);
        return toResponse(feeRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public List<FeeDebtResponse> findDebts(Integer id) {
        FeeEntity fee = findEntity(id);
        List<PaymentEntity> payments = paymentRepository.findByFeeId(id);
        Map<Integer, HouseholdEntity> householdsById = householdRepository.findAll().stream()
                .collect(Collectors.toMap(HouseholdEntity::getId, Function.identity()));

        return payments.stream().map(payment -> {
            HouseholdEntity household = householdsById.get(payment.getHouseholdId());
            BigDecimal debt = payment.getAmountDue()
                    .subtract(payment.getAmountPaid() == null ? BigDecimal.ZERO : payment.getAmountPaid());
            return new FeeDebtResponse(
                    payment.getId(),
                    payment.getHouseholdId(),
                    household == null ? null : household.getHouseholdCode(),
                    household == null ? null : household.getOwnerName(),
                    payment.getAmountDue(),
                    payment.getAmountPaid(),
                    debt,
                    payment.getStatus()
            );
        }).toList();
    }

    private FeeEntity findEntity(Integer id) {
        return feeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khoản thu với id = " + id));
    }

    private UserEntity findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản " + username));
    }

    private void applyRequest(FeeEntity entity, FeeRequest request) {
        entity.setFeeCode(request.feeCode().trim());
        entity.setName(request.name().trim());
        entity.setFeeType(request.feeType().trim());
        entity.setIsMandatory(Boolean.TRUE.equals(request.isMandatory()));
        entity.setCalculationMethod(request.calculationMethod().trim());
        entity.setUnitPrice(request.unitPrice() == null ? BigDecimal.ZERO : request.unitPrice());
        entity.setBillingMonth(request.billingMonth());
        entity.setBillingYear(request.billingYear());
        entity.setStartDate(request.startDate());
        entity.setDueDate(request.dueDate());
        entity.setDescription(normalize(request.description()));
        entity.setStatus(normalize(request.status()) == null ? OPEN : request.status().trim());
    }

    private BigDecimal calculateAmount(FeeEntity fee, HouseholdEntity household) {
        BigDecimal unitPrice = fee.getUnitPrice() == null ? BigDecimal.ZERO : fee.getUnitPrice();
        String method = fee.getCalculationMethod() == null ? "FIXED" : fee.getCalculationMethod();
        BigDecimal amount = switch (method) {
            case "PER_AREA" -> unitPrice.multiply(
                    household.getArea() == null ? BigDecimal.ZERO : household.getArea());
            case "BY_VEHICLE" -> unitPrice.multiply(
                    BigDecimal.valueOf(vehicleRepository.findByHouseholdId(household.getId()).size()));
            case "VOLUNTARY" -> BigDecimal.ZERO;
            default -> unitPrice;
        };
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    private FeeResponse toResponse(FeeEntity entity) {
        return new FeeResponse(
                entity.getId(),
                entity.getFeeCode(),
                entity.getName(),
                entity.getFeeType(),
                entity.getIsMandatory(),
                entity.getCalculationMethod(),
                entity.getUnitPrice(),
                entity.getBillingMonth(),
                entity.getBillingYear(),
                entity.getStartDate(),
                entity.getDueDate(),
                entity.getDescription(),
                entity.getStatus(),
                entity.getCreatedBy(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private PaymentResponse toResponse(PaymentEntity payment,
                                       Map<Integer, HouseholdEntity> households,
                                       Map<Integer, FeeEntity> fees) {
        HouseholdEntity household = households.get(payment.getHouseholdId());
        FeeEntity fee = fees.get(payment.getFeeId());
        return new PaymentResponse(
                payment.getId(),
                payment.getHouseholdId(),
                household == null ? null : household.getHouseholdCode(),
                household == null ? null : household.getOwnerName(),
                payment.getFeeId(),
                fee == null ? null : fee.getName(),
                payment.getAmountDue(),
                payment.getAmountPaid(),
                payment.getPaymentDate(),
                payment.getPaymentMethod(),
                payment.getStatus(),
                payment.getCollectedBy(),
                payment.getNote(),
                payment.getCreatedAt(),
                payment.getUpdatedAt()
        );
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
