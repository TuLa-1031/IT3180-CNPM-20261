package com.bluemoon.service;

import com.bluemoon.dto.notification.NotificationResponse;
import com.bluemoon.entity.NotificationEntity;
import com.bluemoon.entity.UserEntity;
import com.bluemoon.exception.ResourceNotFoundException;
import com.bluemoon.repository.NotificationRepository;
import com.bluemoon.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final NotificationSyncService notificationSyncService;
    private final Map<Integer, Object> syncLocks = new ConcurrentHashMap<>();

    public List<NotificationResponse> list(String username) {
        UserEntity user = findUser(username);
        // Hai màn hình có thể cùng gọi hộp thư một lúc (chuông + trang chủ); khóa theo người dùng
        // để bước quét không tạo trùng thông báo.
        Object lock = syncLocks.computeIfAbsent(user.getId(), key -> new Object());
        synchronized (lock) {
            notificationSyncService.syncFor(user);
        }
        return notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(user.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public NotificationResponse markRead(Integer id, String username) {
        UserEntity user = findUser(username);
        NotificationEntity notification = notificationRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông báo"));
        if (!Boolean.TRUE.equals(notification.getIsRead())) {
            notification.setIsRead(true);
            notificationRepository.save(notification);
        }
        return toResponse(notification);
    }

    @Transactional
    public int markAllRead(String username) {
        return notificationRepository.markAllRead(findUser(username).getId());
    }

    private UserEntity findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản " + username));
    }

    private NotificationResponse toResponse(NotificationEntity notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getContent(),
                notification.getLink(),
                notification.getIsRead(),
                notification.getCreatedAt()
        );
    }
}
