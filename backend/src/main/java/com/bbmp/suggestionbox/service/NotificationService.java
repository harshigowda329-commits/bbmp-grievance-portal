package com.bbmp.suggestionbox.service;

import com.bbmp.suggestionbox.entity.Notification;
import com.bbmp.suggestionbox.entity.User;
import com.bbmp.suggestionbox.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);

    @Autowired
    private NotificationRepository notificationRepository;

    @Transactional
    public Notification sendNotification(User user, Long suggestionId, String title, String message, Notification.Channel channel) {
        Notification notification = new Notification(user, suggestionId, title, message);
        notification.setChannel(channel);
        notification.setDeliveryStatus(Notification.DeliveryStatus.DELIVERED);
        notification.setIsRead(false);

        Notification saved = notificationRepository.save(notification);
        logger.info("Notification sent to user {}: [{}] {}", user.getMobileNumber(), title, message);
        return saved;
    }

    public List<Notification> getUserNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        notificationRepository.findById(notificationId).ifPresent(notif -> {
            if (notif.getUser().getId().equals(userId)) {
                notif.setIsRead(true);
                notificationRepository.save(notif);
            }
        });
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> list = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        for (Notification n : list) {
            n.setIsRead(true);
        }
        notificationRepository.saveAll(list);
    }
}
