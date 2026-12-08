package com.bluemoon.service;

import com.bluemoon.dto.stats.DebtStatsResponse;
import com.bluemoon.dto.stats.FeedbackStatsResponse;
import com.bluemoon.dto.stats.MaintenanceStatsResponse;
import com.bluemoon.dto.stats.ResidentStatsResponse;
import com.bluemoon.dto.stats.RevenueStatsResponse;
import com.bluemoon.dto.stats.StatsOverviewResponse;
import com.bluemoon.entity.EquipmentEntity;
import com.bluemoon.entity.FeeEntity;
import com.bluemoon.entity.FeedbackEntity;
import com.bluemoon.entity.HouseholdEntity;
import com.bluemoon.entity.MaintenanceTaskEntity;
import com.bluemoon.entity.PaymentEntity;
import com.bluemoon.entity.ResidentEntity;
import com.bluemoon.exception.BusinessException;
import com.bluemoon.repository.EquipmentRepository;
import com.bluemoon.repository.FeeRepository;
import com.bluemoon.repository.FeedbackRepository;
import com.bluemoon.repository.HouseholdRepository;
import com.bluemoon.repository.MaintenanceTaskRepository;
import com.bluemoon.repository.PaymentRepository;
import com.bluemoon.repository.ResidentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Số liệu tổng hợp cho Dashboard và trang Thống kê.
 *
 * <p>Dữ liệu đọc từ repository của từng nghiệp vụ; service này không sở hữu bảng nào. Các phép
 * cộng/đếm chạy trên tập dữ liệu hiện có, phù hợp quy mô đồ án; khi dữ liệu lớn có thể chuyển
 * sang truy vấn tổng hợp ở repository.
 */
@Service
@RequiredArgsConstructor
public class StatsService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final HouseholdRepository householdRepository;
    private final ResidentRepository residentRepository;
    private final FeeRepository feeRepository;
    private final PaymentRepository paymentRepository;
    private final FeedbackRepository feedbackRepository;
    private final MaintenanceTaskRepository maintenanceTaskRepository;
    private final EquipmentRepository equipmentRepository;

    @Transactional(readOnly = true)
    public StatsOverviewResponse overview() {
        List<HouseholdEntity> households = householdRepository.findAll();
        List<ResidentEntity> residents = residentRepository.findAll();
        List<PaymentEntity> payments = paymentRepository.findAll();
        List<FeedbackEntity> feedbacks = feedbackRepository.findAll();
        List<MaintenanceTaskEntity> tasks = maintenanceTaskRepository.findAll();
        Map<Integer, FeeEntity> fees = feeMap();
        LocalDate today = LocalDate.now();
        BillingPeriod reportingPeriod = latestPeriod(payments, fees);
        int reportYear = reportingPeriod != null ? reportingPeriod.year() : today.getYear();
        int reportMonth = reportingPeriod != null ? reportingPeriod.month() : today.getMonthValue();

        BigDecimal totalDue = payments.stream()
                .map(payment -> money(payment.getAmountDue()))
                .reduce(ZERO, BigDecimal::add);
        BigDecimal totalPaid = payments.stream()
                .map(payment -> money(payment.getAmountPaid()))
                .reduce(ZERO, BigDecimal::add);
        BigDecimal totalDebt = payments.stream()
                .map(this::debtOf)
                .reduce(ZERO, BigDecimal::add);

        BigDecimal[] currentMonth = monthTotals(payments, fees, reportYear, reportMonth);

        long unpaidPayments = payments.stream()
                .filter(payment -> !"PAID".equals(payment.getStatus()))
                .count();
        long newFeedbacks = feedbacks.stream()
                .filter(feedback -> feedback.getStatus() == FeedbackEntity.Status.NEW)
                .count();
        long openFeedbacks = feedbacks.stream()
                .filter(feedback -> feedback.getStatus() == FeedbackEntity.Status.NEW
                        || feedback.getStatus() == FeedbackEntity.Status.IN_PROGRESS)
                .count();
        long pendingTasks = tasks.stream()
                .filter(task -> "PENDING".equals(task.getStatus()))
                .count();

        return new StatsOverviewResponse(
                reportYear,
                reportMonth,
                households.size(),
                residents.size(),
                totalDue,
                totalPaid,
                totalDebt,
                unpaidPayments,
                newFeedbacks,
                openFeedbacks,
                pendingTasks,
                currentMonth[0],
                currentMonth[1]
        );
    }

    @Transactional(readOnly = true)
    public RevenueStatsResponse revenue(Integer year) {
        List<PaymentEntity> payments = paymentRepository.findAll();
        Map<Integer, FeeEntity> fees = feeMap();
        int targetYear = year != null ? year : latestYear(payments, fees);

        BigDecimal[] dueByMonth = new BigDecimal[13];
        BigDecimal[] paidByMonth = new BigDecimal[13];
        Arrays.fill(dueByMonth, ZERO);
        Arrays.fill(paidByMonth, ZERO);

        for (PaymentEntity payment : payments) {
            BillingPeriod period = periodOf(payment, fees);
            if (period == null || period.year() != targetYear
                    || period.month() < 1 || period.month() > 12) {
                continue;
            }
            dueByMonth[period.month()] = dueByMonth[period.month()].add(money(payment.getAmountDue()));
            paidByMonth[period.month()] = paidByMonth[period.month()].add(money(payment.getAmountPaid()));
        }

        List<RevenueStatsResponse.MonthPoint> months = IntStream.rangeClosed(1, 12)
                .mapToObj(month -> new RevenueStatsResponse.MonthPoint(
                        month, dueByMonth[month], paidByMonth[month]))
                .toList();
        BigDecimal totalDue = Arrays.stream(dueByMonth).reduce(ZERO, BigDecimal::add);
        BigDecimal totalPaid = Arrays.stream(paidByMonth).reduce(ZERO, BigDecimal::add);

        return new RevenueStatsResponse(targetYear, totalDue, totalPaid, months);
    }

    @Transactional(readOnly = true)
    public DebtStatsResponse debts() {
        List<PaymentEntity> payments = paymentRepository.findAll();
        Map<Integer, FeeEntity> fees = feeMap();
        Map<Integer, BigDecimal[]> aggregates = new LinkedHashMap<>();

        for (PaymentEntity payment : payments) {
            BigDecimal debt = debtOf(payment);
            if (debt.signum() <= 0) {
                continue;
            }
            BigDecimal[] sums = aggregates.computeIfAbsent(payment.getFeeId(),
                    key -> new BigDecimal[]{ZERO, ZERO, ZERO});
            sums[0] = sums[0].add(money(payment.getAmountDue()));
            sums[1] = sums[1].add(money(payment.getAmountPaid()));
            sums[2] = sums[2].add(debt);
        }

        List<DebtStatsResponse.DebtItem> items = aggregates.entrySet().stream()
                .map(entry -> {
                    FeeEntity fee = fees.get(entry.getKey());
                    BigDecimal[] sums = entry.getValue();
                    return new DebtStatsResponse.DebtItem(
                            entry.getKey(),
                            fee != null ? fee.getFeeCode() : null,
                            fee != null ? fee.getName() : "Khoản thu #" + entry.getKey(),
                            sums[0],
                            sums[1],
                            sums[2]
                    );
                })
                .sorted(Comparator.comparing(DebtStatsResponse.DebtItem::debt).reversed())
                .toList();
        BigDecimal totalDebt = items.stream()
                .map(DebtStatsResponse.DebtItem::debt)
                .reduce(ZERO, BigDecimal::add);

        return new DebtStatsResponse(totalDebt, items);
    }

    @Transactional(readOnly = true)
    public FeedbackStatsResponse feedbacks(Integer year, Integer quarter) {
        int targetYear = year != null ? year : LocalDate.now().getYear();
        if (quarter != null && (quarter < 1 || quarter > 4)) {
            throw new BusinessException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST,
                    "Quý phải từ 1 đến 4");
        }

        List<FeedbackEntity> inYear = feedbackRepository.findAll().stream()
                .filter(feedback -> feedback.getCreatedAt() != null
                        && feedback.getCreatedAt().getYear() == targetYear)
                .toList();
        List<FeedbackEntity> filtered = quarter == null ? inYear : inYear.stream()
                .filter(feedback -> quarterOf(feedback.getCreatedAt()) == quarter)
                .toList();

        List<FeedbackStatsResponse.StatusCount> byStatus = Arrays.stream(FeedbackEntity.Status.values())
                .map(status -> new FeedbackStatsResponse.StatusCount(
                        status.name(),
                        filtered.stream().filter(feedback -> feedback.getStatus() == status).count()))
                .toList();
        List<FeedbackStatsResponse.QuarterCount> byQuarter = IntStream.rangeClosed(1, 4)
                .mapToObj(value -> new FeedbackStatsResponse.QuarterCount(
                        value,
                        inYear.stream().filter(feedback -> quarterOf(feedback.getCreatedAt()) == value).count()))
                .toList();

        return new FeedbackStatsResponse(targetYear, quarter, filtered.size(), byStatus, byQuarter);
    }

    @Transactional(readOnly = true)
    public MaintenanceStatsResponse maintenance() {
        List<MaintenanceTaskEntity> tasks = maintenanceTaskRepository.findAll();
        List<EquipmentEntity> equipment = equipmentRepository.findAll();

        return new MaintenanceStatsResponse(
                countTasks(tasks, "PENDING"),
                countTasks(tasks, "IN_PROGRESS"),
                countTasks(tasks, "DONE"),
                countTasks(tasks, "CANCELLED"),
                countEquipment(equipment, "ACTIVE"),
                countEquipment(equipment, "BROKEN"),
                countEquipment(equipment, "MAINTENANCE")
        );
    }

    @Transactional(readOnly = true)
    public ResidentStatsResponse residents() {
        List<HouseholdEntity> households = householdRepository.findAll();
        List<ResidentEntity> residents = residentRepository.findAll();

        return new ResidentStatsResponse(
                households.size(),
                households.stream().filter(household -> "ACTIVE".equals(household.getStatus())).count(),
                households.stream().filter(household -> "MOVED_OUT".equals(household.getStatus())).count(),
                residents.size(),
                countResidents(residents, "PERMANENT"),
                countResidents(residents, "TEMPORARY_RESIDENCE"),
                countResidents(residents, "TEMPORARY_ABSENCE"),
                countResidents(residents, "MOVED_OUT")
        );
    }

    private Map<Integer, FeeEntity> feeMap() {
        return feeRepository.findAll().stream()
                .collect(Collectors.toMap(FeeEntity::getId, Function.identity()));
    }

    private BigDecimal[] monthTotals(List<PaymentEntity> payments, Map<Integer, FeeEntity> fees,
                                     int year, int month) {
        BigDecimal due = ZERO;
        BigDecimal paid = ZERO;
        for (PaymentEntity payment : payments) {
            BillingPeriod period = periodOf(payment, fees);
            if (period == null || period.year() != year || period.month() != month) {
                continue;
            }
            due = due.add(money(payment.getAmountDue()));
            paid = paid.add(money(payment.getAmountPaid()));
        }
        return new BigDecimal[]{due, paid};
    }

    /**
     * Kỳ của hóa đơn: ưu tiên tháng/năm của khoản thu, nếu khoản thu không có kỳ thì dùng ngày nộp.
     */
    private BillingPeriod periodOf(PaymentEntity payment, Map<Integer, FeeEntity> fees) {
        FeeEntity fee = fees.get(payment.getFeeId());
        if (fee != null && fee.getBillingMonth() != null) {
            Integer year = fee.getBillingYear() != null
                    ? fee.getBillingYear()
                    : (payment.getPaymentDate() != null ? payment.getPaymentDate().getYear() : null);
            if (year != null) {
                return new BillingPeriod(year, fee.getBillingMonth());
            }
        }
        if (payment.getPaymentDate() != null) {
            LocalDateTime paymentDate = payment.getPaymentDate();
            return new BillingPeriod(paymentDate.getYear(), paymentDate.getMonthValue());
        }
        return null;
    }

    /**
     * Kỳ có dữ liệu gần nhất — dùng cho thẻ "kỳ này" của Dashboard khi dữ liệu mẫu không rơi vào
     * tháng hiện tại. Không có hóa đơn nào thì trả null để nơi gọi dùng tháng hiện tại.
     */
    private BillingPeriod latestPeriod(List<PaymentEntity> payments, Map<Integer, FeeEntity> fees) {
        BillingPeriod latest = null;
        for (PaymentEntity payment : payments) {
            BillingPeriod period = periodOf(payment, fees);
            if (period == null || period.month() < 1 || period.month() > 12) {
                continue;
            }
            if (latest == null
                    || period.year() > latest.year()
                    || (period.year() == latest.year() && period.month() > latest.month())) {
                latest = period;
            }
        }
        return latest;
    }

    private int latestYear(List<PaymentEntity> payments, Map<Integer, FeeEntity> fees) {
        BillingPeriod latest = latestPeriod(payments, fees);
        return latest != null ? latest.year() : LocalDate.now().getYear();
    }

    private BigDecimal debtOf(PaymentEntity payment) {
        return money(payment.getAmountDue())
                .subtract(money(payment.getAmountPaid()))
                .max(ZERO);
    }

    private long countTasks(List<MaintenanceTaskEntity> tasks, String status) {
        return tasks.stream().filter(task -> status.equals(task.getStatus())).count();
    }

    private long countEquipment(List<EquipmentEntity> equipment, String status) {
        return equipment.stream().filter(item -> status.equals(item.getStatus())).count();
    }

    private long countResidents(List<ResidentEntity> residents, String status) {
        return residents.stream()
                .filter(resident -> status.equals(resident.getResidenceStatus()))
                .count();
    }

    private static int quarterOf(LocalDateTime value) {
        return (value.getMonthValue() - 1) / 3 + 1;
    }

    private static BigDecimal money(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private record BillingPeriod(int year, int month) {}
}
