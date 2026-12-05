package com.bluemoon.service;

import com.bluemoon.entity.FeedbackEntity;
import com.bluemoon.entity.FeeEntity;
import com.bluemoon.entity.HouseholdEntity;
import com.bluemoon.entity.MaintenanceTaskEntity;
import com.bluemoon.entity.NotificationEntity;
import com.bluemoon.entity.PaymentEntity;
import com.bluemoon.entity.PaymentTransactionEntity;
import com.bluemoon.entity.ResidentEntity;
import com.bluemoon.entity.TechnicianEntity;
import com.bluemoon.entity.UserEntity;
import com.bluemoon.entity.UtilityBillEntity;
import com.bluemoon.entity.VehicleRegistrationEntity;
import com.bluemoon.repository.FeeRepository;
import com.bluemoon.repository.FeedbackRepository;
import com.bluemoon.repository.HouseholdRepository;
import com.bluemoon.repository.MaintenanceTaskRepository;
import com.bluemoon.repository.NotificationRepository;
import com.bluemoon.repository.PaymentRepository;
import com.bluemoon.repository.PaymentTransactionRepository;
import com.bluemoon.repository.ResidentRepository;
import com.bluemoon.repository.TechnicianRepository;
import com.bluemoon.repository.UtilityBillRepository;
import com.bluemoon.repository.VehicleRegistrationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Sinh thông báo cho hộp thư của người dùng từ dữ liệu nghiệp vụ hiện có.
 *
 * <p>Các UC khác chưa có điểm phát sự kiện dùng chung, nên thông báo được vật chất hóa khi người
 * dùng mở hộp thư. Mỗi thông báo có khóa nghiệp vụ trong {@code link}, nhờ đó gọi lại nhiều lần
 * không tạo bản ghi trùng. Khi UC02/UC03/UC04/UC05 có API ghi, có thể gọi NotificationService
 * ngay tại điểm phát sinh và bỏ bước quét này.
 */
@Service
@RequiredArgsConstructor
public class NotificationSyncService {

    private static final int MAX_NEW_PER_SYNC = 40;

    private final NotificationRepository notificationRepository;
    private final ResidentRepository residentRepository;
    private final PaymentRepository paymentRepository;
    private final FeeRepository feeRepository;
    private final UtilityBillRepository utilityBillRepository;
    private final FeedbackRepository feedbackRepository;
    private final VehicleRegistrationRepository vehicleRegistrationRepository;
    private final MaintenanceTaskRepository maintenanceTaskRepository;
    private final TechnicianRepository technicianRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final HouseholdRepository householdRepository;

    @Transactional
    public void syncFor(UserEntity user) {
        if (user == null || user.getRole() == null) {
            return;
        }
        int[] created = {0};
        switch (user.getRole()) {
            case "RESIDENT" -> syncResident(user, created);
            case "TECHNICIAN" -> syncTechnician(user, created);
            case "ACCOUNTANT" -> syncAccountant(user, created);
            case "MANAGER", "ADMIN" -> syncManagers(user, created);
            default -> {
                // Vai trò khác không có nguồn thông báo nghiệp vụ.
            }
        }
    }

    private void syncResident(UserEntity user, int[] created) {
        if (user.getResidentId() == null) {
            return;
        }
        ResidentEntity resident = residentRepository.findById(user.getResidentId()).orElse(null);
        if (resident == null) {
            return;
        }
        Integer householdId = resident.getHouseholdId();

        Map<Integer, FeeEntity> fees = feeRepository.findAll().stream()
                .collect(Collectors.toMap(FeeEntity::getId, Function.identity()));

        for (PaymentEntity payment : paymentRepository.findByHouseholdId(householdId)) {
            BigDecimal outstanding = money(payment.getAmountDue()).subtract(money(payment.getAmountPaid()));
            if ("PAID".equals(payment.getStatus()) || outstanding.signum() <= 0) {
                continue;
            }
            FeeEntity fee = fees.get(payment.getFeeId());
            String feeName = fee != null ? fee.getName() : "khoản thu #" + payment.getFeeId();
            createIfAbsent(user.getId(), "INVOICE", "Hóa đơn mới",
                    "Hóa đơn " + feeName + " còn " + formatMoney(outstanding) + " chưa nộp.",
                    "/resident/bills?payment=" + payment.getId(), eventTime(payment.getCreatedAt()), created);
        }

        for (UtilityBillEntity bill : utilityBillRepository.findByHouseholdId(householdId)) {
            if ("PAID".equals(bill.getPaymentStatus())) {
                continue;
            }
            String label = serviceLabel(bill.getServiceType());
            createIfAbsent(user.getId(), "UTILITY_BILL", "Hóa đơn " + label,
                    "Hóa đơn " + label + " kỳ " + bill.getBillingMonth() + "/" + bill.getBillingYear()
                            + " còn " + formatMoney(money(bill.getTotalAmount())) + " chưa thanh toán.",
                    "/resident/bills?utility=" + bill.getId(), eventTime(bill.getCreatedAt()), created);
        }

        for (FeedbackEntity feedback : feedbackRepository.findAll()) {
            if (!householdId.equals(feedback.getHouseholdId())) {
                continue;
            }
            String link = "/resident/feedbacks?feedback=" + feedback.getId();
            if (feedback.getResponse() != null && !feedback.getResponse().isBlank()) {
                createIfAbsent(user.getId(), "FEEDBACK_RESPONSE", "Phản ánh đã được phản hồi",
                        "Phản ánh #" + feedback.getId() + " đã có phản hồi từ Ban quản lý.",
                        link, eventTime(feedback.getRespondedAt()), created);
            } else if (feedback.getStatus() == FeedbackEntity.Status.NEW
                    || feedback.getStatus() == FeedbackEntity.Status.IN_PROGRESS) {
                createIfAbsent(user.getId(), "FEEDBACK_OPEN", "Phản ánh đang xử lý",
                        "Phản ánh #" + feedback.getId() + " đang được Ban quản lý xử lý.",
                        link, eventTime(feedback.getCreatedAt()), created);
            }
        }

        for (VehicleRegistrationEntity registration : vehicleRegistrationRepository.findAll()) {
            if (!householdId.equals(registration.getHouseholdId())) {
                continue;
            }
            String link = "/resident/vehicles?registration=" + registration.getId();
            if (registration.getStatus() == VehicleRegistrationEntity.Status.PENDING) {
                createIfAbsent(user.getId(), "VEHICLE_REGISTRATION_PENDING",
                        "Đăng ký gửi xe đang chờ duyệt",
                        "Yêu cầu đăng ký xe " + registration.getLicensePlate() + " đang chờ duyệt.",
                        link, eventTime(registration.getCreatedAt()), created);
                continue;
            }
            String result = registration.getStatus() == VehicleRegistrationEntity.Status.APPROVED
                    ? "đã được duyệt" : "bị từ chối";
            createIfAbsent(user.getId(), "VEHICLE_REGISTRATION", "Đăng ký gửi xe " + result,
                    "Yêu cầu đăng ký xe " + registration.getLicensePlate() + " " + result + ".",
                    link, eventTime(registration.getProcessedAt()), created);
        }
    }

    private void syncTechnician(UserEntity user, int[] created) {
        TechnicianEntity technician = technicianRepository.findByUserId(user.getId()).orElse(null);
        if (technician == null) {
            return;
        }
        for (MaintenanceTaskEntity task : maintenanceTaskRepository.findAll()) {
            if (!technician.getId().equals(task.getTechnicianId())
                    || (!"PENDING".equals(task.getStatus()) && !"IN_PROGRESS".equals(task.getStatus()))) {
                continue;
            }
            createIfAbsent(user.getId(), "TASK_ASSIGNED", "Công việc bảo trì được giao",
                    "Bạn được giao việc \"" + task.getTitle() + "\".",
                    "/maintenance-tasks?task=" + task.getId(),
                    eventTime(task.getUpdatedAt() != null ? task.getUpdatedAt() : task.getCreatedAt()), created);
        }
    }

    private void syncManagers(UserEntity user, int[] created) {
        Map<Integer, HouseholdEntity> households = householdRepository.findAll().stream()
                .collect(Collectors.toMap(HouseholdEntity::getId, Function.identity()));

        for (FeedbackEntity feedback : feedbackRepository.findAll()) {
            if (feedback.getStatus() != FeedbackEntity.Status.NEW) {
                continue;
            }
            HouseholdEntity household = households.get(feedback.getHouseholdId());
            String householdLabel = household != null ? household.getHouseholdCode()
                    : "hộ #" + feedback.getHouseholdId();
            createIfAbsent(user.getId(), "FEEDBACK_NEW", "Phản ánh mới",
                    "Hộ " + householdLabel + " gửi phản ánh #" + feedback.getId() + ".",
                    "/feedbacks?feedback=" + feedback.getId(), eventTime(feedback.getCreatedAt()), created);
        }

        for (VehicleRegistrationEntity registration : vehicleRegistrationRepository.findAll()) {
            if (registration.getStatus() != VehicleRegistrationEntity.Status.PENDING) {
                continue;
            }
            createIfAbsent(user.getId(), "REGISTRATION_NEW", "Yêu cầu đăng ký gửi xe mới",
                    "Hộ #" + registration.getHouseholdId() + " đăng ký xe "
                            + registration.getLicensePlate() + ".",
                    "/vehicles/registrations?registration=" + registration.getId(),
                    eventTime(registration.getCreatedAt()), created);
        }
    }

    private void syncAccountant(UserEntity user, int[] created) {
        for (PaymentTransactionEntity transaction : paymentTransactionRepository.findAll()) {
            if (!"PENDING".equals(transaction.getStatus())) {
                continue;
            }
            createIfAbsent(user.getId(), "TRANSACTION_PENDING", "Giao dịch chờ duyệt",
                    "Giao dịch #" + transaction.getId() + " của phiếu thu #"
                            + transaction.getPaymentId() + " đang chờ duyệt.",
                    "/payments?transaction=" + transaction.getId(),
                    eventTime(transaction.getPaidAt()), created);
        }
    }

    private void createIfAbsent(Integer userId, String type, String title, String content,
                                String link, LocalDateTime eventTime, int[] created) {
        if (created[0] >= MAX_NEW_PER_SYNC) {
            return;
        }
        if (notificationRepository.existsByUserIdAndTypeAndLink(userId, type, link)) {
            return;
        }

        NotificationEntity notification = new NotificationEntity();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(truncate(title, 150));
        notification.setContent(content);
        notification.setLink(truncate(link, 255));
        notification.setIsRead(false);
        notification.setCreatedAt(eventTime);
        notificationRepository.save(notification);
        created[0]++;
    }

    private static BigDecimal money(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static LocalDateTime eventTime(LocalDateTime value) {
        return value != null ? value : LocalDateTime.now();
    }

    private static String formatMoney(BigDecimal value) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
        format.setMaximumFractionDigits(0);
        return format.format(value) + "₫";
    }

    private static String serviceLabel(String serviceType) {
        return switch (serviceType == null ? "" : serviceType) {
            case "ELECTRICITY" -> "tiền điện";
            case "WATER" -> "tiền nước";
            case "INTERNET" -> "internet";
            default -> "dịch vụ";
        };
    }

    private static String truncate(String value, int max) {
        if (value == null || value.length() <= max) {
            return value;
        }
        return value.substring(0, max);
    }
}
