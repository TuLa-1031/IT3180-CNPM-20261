package com.bluemoon.service;

import com.bluemoon.dto.notification.NotificationResponse;
import com.bluemoon.entity.NotificationEntity;
import com.bluemoon.entity.UserEntity;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.NotificationRepository;
import com.bluemoon.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private UserRepository userRepository;
    @Mock private NotificationSyncService notificationSyncService;

    private NotificationService service;

    @BeforeEach
    void setUp() {
        service = new NotificationService(notificationRepository, userRepository, notificationSyncService);
    }

    private UserEntity user() {
        UserEntity entity = new UserEntity();
        entity.setId(7);
        entity.setUsername("cudan");
        entity.setRole("RESIDENT");
        return entity;
    }

    private NotificationEntity notification(int id, boolean read) {
        NotificationEntity entity = new NotificationEntity();
        entity.setId(id);
        entity.setUserId(7);
        entity.setType("INVOICE");
        entity.setTitle("Hóa đơn mới");
        entity.setContent("Còn 100.000₫ chưa nộp.");
        entity.setLink("/resident/bills?payment=10");
        entity.setIsRead(read);
        entity.setCreatedAt(LocalDateTime.of(2026, 12, 5, 9, 0));
        return entity;
    }

    @Test
    void list_syncsThenReturnsNotifications() {
        UserEntity user = user();
        when(userRepository.findByUsername("cudan")).thenReturn(Optional.of(user));
        when(notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(7))
                .thenReturn(List.of(notification(1, false)));

        List<NotificationResponse> result = service.list("cudan");

        assertEquals(1, result.size());
        assertEquals("INVOICE", result.get(0).type());
        assertFalse(result.get(0).isRead());
        verify(notificationSyncService).syncFor(user);
    }

    @Test
    void markRead_marksUnreadNotification() {
        when(userRepository.findByUsername("cudan")).thenReturn(Optional.of(user()));
        NotificationEntity entity = notification(1, false);
        when(notificationRepository.findByIdAndUserId(1, 7)).thenReturn(Optional.of(entity));
        when(notificationRepository.save(any(NotificationEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        NotificationResponse result = service.markRead(1, "cudan");

        assertTrue(result.isRead());
        assertTrue(entity.getIsRead());
        verify(notificationRepository).save(entity);
    }

    @Test
    void markRead_otherUserNotification_throwsNotFound() {
        when(userRepository.findByUsername("cudan")).thenReturn(Optional.of(user()));
        when(notificationRepository.findByIdAndUserId(99, 7)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.markRead(99, "cudan"));
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void markAllRead_returnsUpdatedCount() {
        when(userRepository.findByUsername("cudan")).thenReturn(Optional.of(user()));
        when(notificationRepository.markAllRead(7)).thenReturn(2);

        assertEquals(2, service.markAllRead("cudan"));
    }
}
