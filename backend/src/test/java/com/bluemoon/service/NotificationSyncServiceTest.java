package com.bluemoon.service;

import com.bluemoon.entity.FeeEntity;
import com.bluemoon.entity.FeedbackEntity;
import com.bluemoon.entity.HouseholdEntity;
import com.bluemoon.entity.MaintenanceTaskEntity;
import com.bluemoon.entity.NotificationEntity;
import com.bluemoon.entity.PaymentEntity;
import com.bluemoon.entity.ResidentEntity;
import com.bluemoon.entity.TechnicianEntity;
import com.bluemoon.entity.VehicleRegistrationEntity;
import com.bluemoon.entity.UserEntity;
import com.bluemoon.enums.TechnicianStatus;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationSyncServiceTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private ResidentRepository residentRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private FeeRepository feeRepository;
    @Mock private UtilityBillRepository utilityBillRepository;
    @Mock private FeedbackRepository feedbackRepository;
    @Mock private VehicleRegistrationRepository vehicleRegistrationRepository;
    @Mock private MaintenanceTaskRepository maintenanceTaskRepository;
    @Mock private TechnicianRepository technicianRepository;
    @Mock private PaymentTransactionRepository paymentTransactionRepository;
    @Mock private HouseholdRepository householdRepository;

    private NotificationSyncService service;

    @BeforeEach
    void setUp() {
        service = new NotificationSyncService(
                notificationRepository,
                residentRepository,
                paymentRepository,
                feeRepository,
                utilityBillRepository,
                feedbackRepository,
                vehicleRegistrationRepository,
                maintenanceTaskRepository,
                technicianRepository,
                paymentTransactionRepository,
                householdRepository
        );
    }

    private UserEntity user(int id, String role, Integer residentId) {
        UserEntity entity = new UserEntity();
        entity.setId(id);
        entity.setUsername("user" + id);
        entity.setRole(role);
        entity.setResidentId(residentId);
        return entity;
    }

    private ResidentEntity resident(int id, int householdId) {
        ResidentEntity entity = new ResidentEntity();
        entity.setId(id);
        entity.setHouseholdId(householdId);
        return entity;
    }

    private FeeEntity fee(int id) {
        FeeEntity entity = new FeeEntity();
        entity.setId(id);
        entity.setName("Phí dịch vụ");
        return entity;
    }

    private PaymentEntity payment(int id, int feeId) {
        PaymentEntity entity = new PaymentEntity();
        entity.setId(id);
        entity.setFeeId(feeId);
        entity.setAmountDue(new BigDecimal("500000"));
        entity.setAmountPaid(BigDecimal.ZERO);
        entity.setStatus("UNPAID");
        entity.setCreatedAt(LocalDateTime.of(2026, 12, 1, 8, 0));
        return entity;
    }

    @Test
    void syncFor_resident_createsInvoiceNotification() {
        UserEntity user = user(7, "RESIDENT", 1);
        when(residentRepository.findById(1)).thenReturn(Optional.of(resident(1, 3)));
        when(feeRepository.findAll()).thenReturn(List.of(fee(2)));
        when(paymentRepository.findByHouseholdId(3)).thenReturn(List.of(payment(10, 2)));
        when(utilityBillRepository.findByHouseholdId(3)).thenReturn(List.of());
        when(feedbackRepository.findAll()).thenReturn(List.of());
        when(vehicleRegistrationRepository.findAll()).thenReturn(List.of());
        when(notificationRepository.existsByUserIdAndTypeAndLink(
                7, "INVOICE", "/resident/bills?payment=10")).thenReturn(false);

        service.syncFor(user);

        ArgumentCaptor<NotificationEntity> captor = ArgumentCaptor.forClass(NotificationEntity.class);
        verify(notificationRepository).save(captor.capture());
        NotificationEntity saved = captor.getValue();
        assertEquals(7, saved.getUserId());
        assertEquals("INVOICE", saved.getType());
        assertEquals("Hóa đơn mới", saved.getTitle());
        assertEquals("/resident/bills?payment=10", saved.getLink());
        assertFalse(saved.getIsRead());
        assertTrue(saved.getContent().contains("500.000"));
    }

    @Test
    void syncFor_resident_createsOpenFeedbackAndPendingVehicleNotifications() {
        UserEntity user = user(7, "RESIDENT", 1);
        when(residentRepository.findById(1)).thenReturn(Optional.of(resident(1, 3)));
        when(feeRepository.findAll()).thenReturn(List.of());
        when(paymentRepository.findByHouseholdId(3)).thenReturn(List.of());
        when(utilityBillRepository.findByHouseholdId(3)).thenReturn(List.of());

        FeedbackEntity feedback = new FeedbackEntity();
        feedback.setId(9);
        feedback.setHouseholdId(3);
        feedback.setStatus(FeedbackEntity.Status.NEW);
        feedback.setCreatedAt(LocalDateTime.of(2026, 12, 4, 9, 0));

        VehicleRegistrationEntity registration = new VehicleRegistrationEntity();
        registration.setId(4);
        registration.setHouseholdId(3);
        registration.setLicensePlate("29A-12345");
        registration.setStatus(VehicleRegistrationEntity.Status.PENDING);
        registration.setCreatedAt(LocalDateTime.of(2026, 12, 4, 10, 0));

        when(feedbackRepository.findAll()).thenReturn(List.of(feedback));
        when(vehicleRegistrationRepository.findAll()).thenReturn(List.of(registration));
        when(notificationRepository.existsByUserIdAndTypeAndLink(
                7, "FEEDBACK_OPEN", "/resident/feedbacks?feedback=9")).thenReturn(false);
        when(notificationRepository.existsByUserIdAndTypeAndLink(
                7, "VEHICLE_REGISTRATION_PENDING", "/resident/vehicles?registration=4")).thenReturn(false);

        service.syncFor(user);

        ArgumentCaptor<NotificationEntity> captor = ArgumentCaptor.forClass(NotificationEntity.class);
        verify(notificationRepository, times(2)).save(captor.capture());
        assertEquals("FEEDBACK_OPEN", captor.getAllValues().get(0).getType());
        assertEquals("VEHICLE_REGISTRATION_PENDING", captor.getAllValues().get(1).getType());
    }

    @Test
    void syncFor_resident_doesNotDuplicateExistingNotification() {
        UserEntity user = user(7, "RESIDENT", 1);
        when(residentRepository.findById(1)).thenReturn(Optional.of(resident(1, 3)));
        when(feeRepository.findAll()).thenReturn(List.of(fee(2)));
        when(paymentRepository.findByHouseholdId(3)).thenReturn(List.of(payment(10, 2)));
        when(notificationRepository.existsByUserIdAndTypeAndLink(
                7, "INVOICE", "/resident/bills?payment=10")).thenReturn(true);

        service.syncFor(user);

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void syncFor_technician_createsAssignedTaskNotification() {
        UserEntity user = user(4, "TECHNICIAN", null);
        TechnicianEntity technician = new TechnicianEntity();
        technician.setId(1);
        technician.setUserId(4);
        technician.setStatus(TechnicianStatus.ACTIVE);

        MaintenanceTaskEntity task = new MaintenanceTaskEntity();
        task.setId(5);
        task.setTechnicianId(1);
        task.setTitle("Sửa thang máy");
        task.setStatus("PENDING");
        task.setCreatedAt(LocalDateTime.of(2026, 12, 2, 9, 0));

        when(technicianRepository.findByUserId(4)).thenReturn(Optional.of(technician));
        when(maintenanceTaskRepository.findAll()).thenReturn(List.of(task));
        when(notificationRepository.existsByUserIdAndTypeAndLink(
                4, "TASK_ASSIGNED", "/maintenance-tasks?task=5")).thenReturn(false);

        service.syncFor(user);

        ArgumentCaptor<NotificationEntity> captor = ArgumentCaptor.forClass(NotificationEntity.class);
        verify(notificationRepository).save(captor.capture());
        assertEquals("TASK_ASSIGNED", captor.getValue().getType());
        assertEquals("/maintenance-tasks?task=5", captor.getValue().getLink());
    }

    @Test
    void syncFor_manager_createsNewFeedbackNotification() {
        UserEntity user = user(1, "MANAGER", null);
        HouseholdEntity household = new HouseholdEntity();
        household.setId(3);
        household.setHouseholdCode("BM-0601");

        FeedbackEntity feedback = new FeedbackEntity();
        feedback.setId(8);
        feedback.setHouseholdId(3);
        feedback.setStatus(FeedbackEntity.Status.NEW);
        feedback.setCreatedAt(LocalDateTime.of(2026, 12, 3, 10, 0));

        when(householdRepository.findAll()).thenReturn(List.of(household));
        when(feedbackRepository.findAll()).thenReturn(List.of(feedback));
        when(vehicleRegistrationRepository.findAll()).thenReturn(List.of());
        when(notificationRepository.existsByUserIdAndTypeAndLink(
                1, "FEEDBACK_NEW", "/feedbacks?feedback=8")).thenReturn(false);

        service.syncFor(user);

        ArgumentCaptor<NotificationEntity> captor = ArgumentCaptor.forClass(NotificationEntity.class);
        verify(notificationRepository).save(captor.capture());
        assertEquals("FEEDBACK_NEW", captor.getValue().getType());
        assertTrue(captor.getValue().getContent().contains("BM-0601"));
    }
}
