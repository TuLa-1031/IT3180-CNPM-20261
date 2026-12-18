package com.bluemoon.service;

import com.bluemoon.dto.ErrorResponse;
import com.bluemoon.dto.PageResponse;
import com.bluemoon.dto.payment.PaymentResponse;
import com.bluemoon.dto.payment.PaymentTransactionRequest;
import com.bluemoon.dto.payment.PaymentTransactionResponse;
import com.bluemoon.entity.FeeEntity;
import com.bluemoon.entity.HouseholdEntity;
import com.bluemoon.entity.PaymentEntity;
import com.bluemoon.entity.PaymentTransactionEntity;
import com.bluemoon.entity.UserEntity;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.FeeRepository;
import com.bluemoon.repository.HouseholdRepository;
import com.bluemoon.repository.PaymentRepository;
import com.bluemoon.repository.PaymentTransactionRepository;
import com.bluemoon.repository.ResidentRepository;
import com.bluemoon.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final String PENDING = "PENDING";
    private static final String APPROVED = "APPROVED";
    private static final String REJECTED = "REJECTED";

    private final PaymentRepository paymentRepository;
    private final PaymentTransactionRepository transactionRepository;
    private final HouseholdRepository householdRepository;
    private final FeeRepository feeRepository;
    private final UserRepository userRepository;
    private final ResidentRepository residentRepository;

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> findAll(Integer feeId, Integer householdId, String status, String username,
                                                  int page, int size) {
        Integer ownHouseholdId = residentHouseholdId(username);
        if (ownHouseholdId != null) {
            if (householdId != null && !ownHouseholdId.equals(householdId)) {
                throw new ResourceNotFoundException("Không tìm thấy phiếu thu của hộ gia đình khác");
            }
            householdId = ownHouseholdId;
        }
        List<PaymentEntity> payments = paymentRepository.search(feeId, householdId, normalize(status));
        return PageResponse.slice(toResponses(payments), page, size);
    }

    @Transactional(readOnly = true)
    public PaymentResponse findById(Integer id, String username) {
        return toResponse(findEntityForCaller(id, username));
    }

    @Transactional(readOnly = true)
    public List<PaymentTransactionResponse> findTransactions(Integer paymentId, String username) {
        findEntityForCaller(paymentId, username);
        return transactionRepository.findByPaymentId(paymentId).stream()
                .map(this::toResponse)
                .toList();
    }

    /** Ghi nhận một lần nộp tiền: giao dịch ở trạng thái PENDING cho tới khi kế toán duyệt. */
    @Transactional
    public PaymentTransactionResponse createTransaction(Integer paymentId, PaymentTransactionRequest request,
                                                      String username) {
        PaymentEntity payment = findEntityForCaller(paymentId, username);
        UserEntity user = findUser(username);

        BigDecimal outstanding = outstanding(payment);
        BigDecimal amount = request.amount();
        if (outstanding.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("PAYMENT_OVERPAY", HttpStatus.CONFLICT,
                    "Phiếu thu đã nộp đủ, không thể nộp thêm");
        }
        if (amount.compareTo(outstanding) > 0) {
            throw new BusinessException("PAYMENT_OVERPAY", HttpStatus.CONFLICT,
                    "Số tiền nộp vượt quá dư nợ còn lại",
                    List.of(new ErrorResponse.FieldError("amount", "vượt quá dư nợ")));
        }

        PaymentTransactionEntity entity = new PaymentTransactionEntity();
        entity.setPaymentId(paymentId);
        entity.setAmount(amount);
        entity.setMethod(request.method().trim());
        entity.setPaidAt(LocalDateTime.now());
        entity.setStatus(PENDING);
        entity.setRecordedBy(user.getId());
        entity.setNote(normalize(request.note()));
        // Id do DB sinh, nên lưu trước rồi mới gắn mã biên lai duy nhất.
        entity = transactionRepository.save(entity);
        entity.setTransactionCode(transactionCode(entity));
        return toResponse(transactionRepository.save(entity));
    }

    /** Mã biên lai cố định theo khóa chính: GD-<yyyyMM>-<transactionId>. */
    private String transactionCode(PaymentTransactionEntity entity) {
        LocalDateTime paidAt = entity.getPaidAt() == null ? LocalDateTime.now() : entity.getPaidAt();
        return "GD-%s-%d".formatted(paidAt.format(DateTimeFormatter.ofPattern("yyyyMM")), entity.getId());
    }

    /** Duyệt giao dịch: cộng amount vào amount_paid của phiếu thu, không duyệt quá dư nợ. */
    @Transactional
    public PaymentTransactionResponse approve(Integer id, String username) {
        PaymentTransactionEntity entity = findTransaction(id);
        ensurePending(entity);
        PaymentEntity payment = findEntity(entity.getPaymentId());
        UserEntity user = findUser(username);

        BigDecimal outstanding = outstanding(payment);
        if (entity.getAmount().compareTo(outstanding) > 0) {
            throw new BusinessException("PAYMENT_OVERPAY", HttpStatus.CONFLICT,
                    "Số tiền duyệt vượt quá dư nợ còn lại");
        }

        LocalDateTime now = LocalDateTime.now();
        BigDecimal paid = payment.getAmountPaid() == null ? BigDecimal.ZERO : payment.getAmountPaid();
        payment.setAmountPaid(paid.add(entity.getAmount()));
        payment.setPaymentDate(now);
        payment.setPaymentMethod(entity.getMethod());
        payment.setCollectedBy(user.getId());
        payment.setStatus(payment.getAmountPaid().compareTo(payment.getAmountDue()) >= 0 ? "PAID" : "PARTIAL");
        paymentRepository.save(payment);

        entity.setStatus(APPROVED);
        entity.setApprovedBy(user.getId());
        entity.setApprovedAt(now);
        return toResponse(transactionRepository.save(entity));
    }

    @Transactional
    public PaymentTransactionResponse reject(Integer id, String username) {
        PaymentTransactionEntity entity = findTransaction(id);
        ensurePending(entity);
        UserEntity user = findUser(username);

        entity.setStatus(REJECTED);
        entity.setApprovedBy(user.getId());
        entity.setApprovedAt(LocalDateTime.now());
        return toResponse(transactionRepository.save(entity));
    }

    private void ensurePending(PaymentTransactionEntity entity) {
        if (!PENDING.equals(entity.getStatus())) {
            throw new BusinessException("TRANSACTION_ALREADY_APPROVED", HttpStatus.CONFLICT,
                    "Giao dịch đã được duyệt hoặc từ chối, không thể xử lý lại");
        }
    }

    private BigDecimal outstanding(PaymentEntity payment) {
        BigDecimal due = payment.getAmountDue() == null ? BigDecimal.ZERO : payment.getAmountDue();
        BigDecimal paid = payment.getAmountPaid() == null ? BigDecimal.ZERO : payment.getAmountPaid();
        return due.subtract(paid);
    }

    private PaymentEntity findEntity(Integer id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu thu với id = " + id));
    }

    /** Cư dân chỉ thao tác trên phiếu thu của hộ mình; hộ khác trả 404 để không lộ sự tồn tại. */
    private PaymentEntity findEntityForCaller(Integer id, String username) {
        PaymentEntity payment = findEntity(id);
        Integer ownHouseholdId = residentHouseholdId(username);
        if (ownHouseholdId != null && !ownHouseholdId.equals(payment.getHouseholdId())) {
            throw new ResourceNotFoundException("Không tìm thấy phiếu thu với id = " + id);
        }
        return payment;
    }

    /** null nếu không phải cư dân; ngược lại là household_id gắn với tài khoản. */
    private Integer residentHouseholdId(String username) {
        if (username == null) return null;
        UserEntity user = findUser(username);
        if (!"RESIDENT".equals(user.getRole())) return null;
        if (user.getResidentId() == null) {
            throw new ResourceNotFoundException("Tài khoản cư dân chưa được liên kết với nhân khẩu");
        }
        return residentRepository.findById(user.getResidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhân khẩu"))
                .getHouseholdId();
    }

    private PaymentTransactionEntity findTransaction(Integer id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch với id = " + id));
    }

    private UserEntity findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản " + username));
    }

    private List<PaymentResponse> toResponses(List<PaymentEntity> payments) {
        Map<Integer, HouseholdEntity> households = householdRepository.findAll().stream()
                .collect(Collectors.toMap(HouseholdEntity::getId, Function.identity()));
        Map<Integer, FeeEntity> fees = feeRepository.findAll().stream()
                .collect(Collectors.toMap(FeeEntity::getId, Function.identity()));
        return payments.stream().map(payment -> toResponse(payment, households, fees)).toList();
    }

    private PaymentResponse toResponse(PaymentEntity payment) {
        return toResponse(payment,
                householdRepository.findAll().stream()
                        .collect(Collectors.toMap(HouseholdEntity::getId, Function.identity())),
                feeRepository.findAll().stream()
                        .collect(Collectors.toMap(FeeEntity::getId, Function.identity())));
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

    private PaymentTransactionResponse toResponse(PaymentTransactionEntity entity) {
        return new PaymentTransactionResponse(
                entity.getId(),
                entity.getPaymentId(),
                entity.getAmount(),
                entity.getMethod(),
                entity.getPaidAt(),
                entity.getStatus(),
                entity.getRecordedBy(),
                entity.getApprovedBy(),
                entity.getApprovedAt(),
                entity.getNote(),
                entity.getCreatedAt(),
                entity.getTransactionCode()
        );
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
