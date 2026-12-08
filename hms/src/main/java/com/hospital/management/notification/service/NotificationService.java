package com.hospital.management.notification.service;

import com.hospital.management.notification.entity.AppNotification;
import com.hospital.management.notification.repository.NotificationRepository;
import com.hospital.management.user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notificationRepository;

    @Transactional
    public void notify(User user, String type, String title, String body) {
        if (user == null) {
            return;
        }
        AppNotification notification = new AppNotification();
        notification.setUser(user);
        notification.setType(type);
        notification.setTitle(title);
        notification.setBody(body);
        notification.setReadFlag(false);
        notificationRepository.save(notification);
        log.info("Notification [{}] for user {}", type, user.getUsername());
    }

    public List<AppNotification> latest(User user) {
        return notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(user.getId());
    }

    public long unread(User user) {
        return notificationRepository.countByUserIdAndReadFlagFalse(user.getId());
    }

    @Transactional
    public void markRead(Long id, User user) {
        AppNotification notification = notificationRepository.findById(id).orElse(null);
        if (notification != null && notification.getUser().getId().equals(user.getId())) {
            notification.setReadFlag(true);
        }
    }
}
