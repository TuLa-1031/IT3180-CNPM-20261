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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatsServiceTest {

    @Mock private HouseholdRepository householdRepository;
    @Mock private ResidentRepository residentRepository;
    @Mock private FeeRepository feeRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private FeedbackRepository feedbackRepository;
    @Mock private MaintenanceTaskRepository maintenanceTaskRepository;
    @Mock private EquipmentRepository equipmentRepository;

    private StatsService service;

    @BeforeEach
    void setUp() {
        service = new StatsService(
                householdRepository,
                residentRepository,
                feeRepository,
                paymentRepository,
                feedbackRepository,
                maintenanceTaskRepository,
                equipmentRepository
        );
    }

    private FeeEntity fee(int id, int month, int year) {
        FeeEntity entity = new FeeEntity();
        entity.setId(id);
        entity.setFeeCode("FEE-" + id);
        entity.setName("Khoản thu " + id);
        entity.setBillingMonth(month);
        entity.setBillingYear(year);
        return entity;
    }

    private PaymentEntity payment(int id, int feeId, String due, String paid,
                                  String status, LocalDateTime paymentDate) {
        PaymentEntity entity = new PaymentEntity();
        entity.setId(id);
        entity.setFeeId(feeId);
        entity.setAmountDue(new BigDecimal(due));
        entity.setAmountPaid(new BigDecimal(paid));
        entity.setStatus(status);
        entity.setPaymentDate(paymentDate);
        entity.setCreatedAt(paymentDate);
        return entity;
    }

    private FeedbackEntity feedback(int id, FeedbackEntity.Status status, LocalDateTime createdAt) {
        FeedbackEntity entity = new FeedbackEntity();
        entity.setId(id);
        entity.setStatus(status);
        entity.setCreatedAt(createdAt);
        return entity;
    }

    private HouseholdEntity household(int id, String status) {
        HouseholdEntity entity = new HouseholdEntity();
        entity.setId(id);
        entity.setStatus(status);
        return entity;
    }

    private ResidentEntity resident(int id, String status) {
        ResidentEntity entity = new ResidentEntity();
        entity.setId(id);
        entity.setResidenceStatus(status);
        return entity;
    }

    private MaintenanceTaskEntity task(int id, String status) {
        MaintenanceTaskEntity entity = new MaintenanceTaskEntity();
        entity.setId(id);
        entity.setStatus(status);
        return entity;
    }

    private EquipmentEntity equipment(int id, String status) {
        EquipmentEntity entity = new EquipmentEntity();
        entity.setId(id);
        entity.setStatus(status);
        return entity;
    }

    @Test
    void overview_aggregatesCountsAndCurrentMonth() {
        LocalDate today = LocalDate.now();
        LocalDate previousMonth = today.minusMonths(1);

        List<FeeEntity> fees = List.of(
                fee(1, today.getMonthValue(), today.getYear()),
                fee(2, today.getMonthValue(), today.getYear()),
                fee(3, previousMonth.getMonthValue(), previousMonth.getYear())
        );
        List<PaymentEntity> payments = List.of(
                payment(1, 1, "500000", "500000", "PAID", today.atStartOfDay()),
                payment(2, 2, "300000", "0", "UNPAID", today.atStartOfDay()),
                payment(3, 3, "200000", "100000", "PARTIAL", previousMonth.atStartOfDay())
        );

        when(householdRepository.findAll()).thenReturn(List.of(household(1, "ACTIVE"), household(2, "MOVED_OUT")));
        when(residentRepository.findAll()).thenReturn(List.of(
                resident(1, "PERMANENT"), resident(2, "TEMPORARY_RESIDENCE"), resident(3, "MOVED_OUT")));
        when(feeRepository.findAll()).thenReturn(fees);
        when(paymentRepository.findAll()).thenReturn(payments);
        when(feedbackRepository.findAll()).thenReturn(List.of(
                feedback(1, FeedbackEntity.Status.NEW, today.atStartOfDay()),
                feedback(2, FeedbackEntity.Status.IN_PROGRESS, today.atStartOfDay()),
                feedback(3, FeedbackEntity.Status.RESOLVED, today.atStartOfDay())
        ));
        when(maintenanceTaskRepository.findAll()).thenReturn(List.of(
                task(1, "PENDING"), task(2, "DONE")));

        StatsOverviewResponse overview = service.overview();

        assertEquals(2, overview.households());
        assertEquals(3, overview.residents());
        assertEquals(0, new BigDecimal("1000000").compareTo(overview.totalDue()));
        assertEquals(0, new BigDecimal("600000").compareTo(overview.totalPaid()));
        assertEquals(0, new BigDecimal("400000").compareTo(overview.totalDebt()));
        assertEquals(2, overview.unpaidPayments());
        assertEquals(1, overview.newFeedbacks());
        assertEquals(2, overview.openFeedbacks());
        assertEquals(1, overview.pendingTasks());
        assertEquals(0, new BigDecimal("800000").compareTo(overview.currentMonthDue()));
        assertEquals(0, new BigDecimal("500000").compareTo(overview.currentMonthPaid()));
        assertEquals(today.getMonthValue(), overview.month());
        assertEquals(today.getYear(), overview.year());
    }

    @Test
    void revenue_groupsPaymentsByFeeBillingPeriod() {
        when(feeRepository.findAll()).thenReturn(List.of(fee(1, 1, 2026), fee(2, 2, 2026)));
        when(paymentRepository.findAll()).thenReturn(List.of(
                payment(1, 1, "100000", "100000", "PAID", LocalDateTime.of(2026, 1, 5, 10, 0)),
                payment(2, 2, "200000", "50000", "PARTIAL", LocalDateTime.of(2026, 2, 6, 10, 0))
        ));

        RevenueStatsResponse revenue = service.revenue(2026);

        assertEquals(12, revenue.months().size());
        assertEquals(0, new BigDecimal("300000").compareTo(revenue.totalDue()));
        assertEquals(0, new BigDecimal("150000").compareTo(revenue.totalPaid()));
        assertEquals(0, new BigDecimal("100000").compareTo(revenue.months().get(0).due()));
        assertEquals(0, new BigDecimal("100000").compareTo(revenue.months().get(0).paid()));
        assertEquals(0, new BigDecimal("200000").compareTo(revenue.months().get(1).due()));
        assertEquals(0, new BigDecimal("50000").compareTo(revenue.months().get(1).paid()));
        assertEquals(0, BigDecimal.ZERO.compareTo(revenue.months().get(2).due()));
    }

    @Test
    void debts_groupsByFeeAndSortsByDebt() {
        when(feeRepository.findAll()).thenReturn(List.of(fee(1, 1, 2026), fee(2, 2, 2026)));
        when(paymentRepository.findAll()).thenReturn(List.of(
                payment(1, 1, "100000", "40000", "PARTIAL", LocalDateTime.of(2026, 1, 5, 10, 0)),
                payment(2, 1, "200000", "200000", "PAID", LocalDateTime.of(2026, 1, 6, 10, 0)),
                payment(3, 2, "300000", "0", "UNPAID", LocalDateTime.of(2026, 2, 6, 10, 0))
        ));

        DebtStatsResponse debts = service.debts();

        assertEquals(0, new BigDecimal("360000").compareTo(debts.totalDebt()));
        assertEquals(2, debts.items().size());
        assertEquals(2, debts.items().get(0).feeId());
        assertEquals(0, new BigDecimal("300000").compareTo(debts.items().get(0).debt()));
        assertEquals(1, debts.items().get(1).feeId());
        assertEquals(0, new BigDecimal("60000").compareTo(debts.items().get(1).debt()));
    }

    @Test
    void feedbacks_invalidQuarter_throwsValidationError() {
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.feedbacks(2026, 5));

        assertEquals("VALIDATION_ERROR", error.getCode());
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
    }

    @Test
    void feedbacks_countsByStatusAndQuarter() {
        when(feedbackRepository.findAll()).thenReturn(List.of(
                feedback(1, FeedbackEntity.Status.NEW, LocalDateTime.of(2026, 1, 10, 8, 0)),
                feedback(2, FeedbackEntity.Status.NEW, LocalDateTime.of(2026, 4, 10, 8, 0)),
                feedback(3, FeedbackEntity.Status.RESOLVED, LocalDateTime.of(2026, 7, 10, 8, 0)),
                feedback(4, FeedbackEntity.Status.NEW, LocalDateTime.of(2025, 12, 10, 8, 0))
        ));

        FeedbackStatsResponse stats = service.feedbacks(2026, 2);

        assertEquals(1, stats.total());
        assertEquals(1, stats.byStatus().stream()
                .filter(item -> "NEW".equals(item.status()))
                .findFirst().orElseThrow().count());
        assertEquals(1, stats.byQuarter().stream()
                .filter(item -> item.quarter() == 2)
                .findFirst().orElseThrow().count());
    }

    @Test
    void maintenance_countsTaskAndEquipmentStatuses() {
        when(maintenanceTaskRepository.findAll()).thenReturn(List.of(
                task(1, "PENDING"), task(2, "IN_PROGRESS"), task(3, "IN_PROGRESS"),
                task(4, "DONE"), task(5, "CANCELLED")));
        when(equipmentRepository.findAll()).thenReturn(List.of(
                equipment(1, "ACTIVE"), equipment(2, "BROKEN"), equipment(3, "MAINTENANCE")));

        MaintenanceStatsResponse stats = service.maintenance();

        assertEquals(1, stats.pending());
        assertEquals(2, stats.inProgress());
        assertEquals(1, stats.done());
        assertEquals(1, stats.cancelled());
        assertEquals(1, stats.equipmentActive());
        assertEquals(1, stats.equipmentBroken());
        assertEquals(1, stats.equipmentMaintenance());
    }

    @Test
    void residents_countsHouseholdAndResidenceStatuses() {
        when(householdRepository.findAll()).thenReturn(List.of(
                household(1, "ACTIVE"), household(2, "ACTIVE"), household(3, "MOVED_OUT")));
        when(residentRepository.findAll()).thenReturn(List.of(
                resident(1, "PERMANENT"), resident(2, "TEMPORARY_RESIDENCE"),
                resident(3, "TEMPORARY_ABSENCE"), resident(4, "MOVED_OUT")));

        ResidentStatsResponse stats = service.residents();

        assertEquals(3, stats.households());
        assertEquals(2, stats.activeHouseholds());
        assertEquals(1, stats.movedOutHouseholds());
        assertEquals(4, stats.residents());
        assertEquals(1, stats.permanent());
        assertEquals(1, stats.temporaryResidence());
        assertEquals(1, stats.temporaryAbsence());
        assertEquals(1, stats.movedOutResidents());
    }
}
