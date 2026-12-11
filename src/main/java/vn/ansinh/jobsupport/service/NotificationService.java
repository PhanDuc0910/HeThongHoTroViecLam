package vn.ansinh.jobsupport.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.ansinh.jobsupport.common.ResourceNotFoundException;
import vn.ansinh.jobsupport.dto.CommunicationDtos.NotificationDto;
import vn.ansinh.jobsupport.entity.Notification;
import vn.ansinh.jobsupport.entity.User;
import vn.ansinh.jobsupport.entity.enums.NotificationType;
import vn.ansinh.jobsupport.entity.enums.Role;
import vn.ansinh.jobsupport.repository.NotificationRepository;
import vn.ansinh.jobsupport.repository.UserRepository;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void notifyUser(User user, NotificationType type, String title, String content, String linkUrl) {
        if (user == null) return;
        Notification n = new Notification();
        n.setUser(user);
        n.setType(type);
        n.setTitle(title);
        n.setContent(content);
        n.setLinkUrl(linkUrl);
        notificationRepository.save(n);
    }

    @Transactional
    public void notifyAdmins(NotificationType type, String title, String content, String linkUrl) {
        List<User> admins = userRepository.findByRoleOrderByCreatedAtDesc(Role.ADMIN);
        for (User admin : admins) {
            notifyUser(admin, type, title, content, linkUrl);
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getMyNotifications(Long userId) {
        return notificationRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markRead(Long userId, Long notificationId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông báo."));
        if (n.getUser().getId().equals(userId)) {
            n.setRead(true);
            notificationRepository.save(n);
        }
    }

    @Transactional
    public void markAllRead(Long userId) {
        notificationRepository.markAllReadByUserId(userId);
    }

    private NotificationDto toDto(Notification n) {
        return new NotificationDto(
                n.getId(),
                n.getType(),
                n.getTitle(),
                n.getContent(),
                n.getLinkUrl(),
                n.isRead(),
                n.getCreatedAt()
        );
    }
}
