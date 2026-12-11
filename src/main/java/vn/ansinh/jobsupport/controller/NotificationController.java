package vn.ansinh.jobsupport.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.ansinh.jobsupport.common.ApiResponse;
import vn.ansinh.jobsupport.dto.CommunicationDtos.NotificationDto;
import vn.ansinh.jobsupport.security.CustomUserDetails;
import vn.ansinh.jobsupport.service.NotificationService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> list(@AuthenticationPrincipal CustomUserDetails user) {
        List<NotificationDto> items = notificationService.getMyNotifications(user.getId());
        long unreadCount = notificationService.getUnreadCount(user.getId());
        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "items", items,
                "unreadCount", unreadCount
        )));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<ApiResponse<Void>> markRead(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id) {
        notificationService.markRead(user.getId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Đã đánh dấu đã đọc.", null));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllRead(@AuthenticationPrincipal CustomUserDetails user) {
        notificationService.markAllRead(user.getId());
        return ResponseEntity.ok(ApiResponse.ok("Đã đánh dấu đọc toàn bộ thông báo.", null));
    }
}
