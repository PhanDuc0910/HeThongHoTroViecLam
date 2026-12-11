package vn.ansinh.jobsupport.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import vn.ansinh.jobsupport.entity.enums.NotificationType;
import vn.ansinh.jobsupport.entity.enums.Role;

import java.time.LocalDateTime;

public final class CommunicationDtos {
    private CommunicationDtos() {}

    public record SendMessageRequest(
            @NotNull(message = "Thiếu người nhận tin nhắn")
            Long receiverId,
            Long applicationId,
            @NotBlank(message = "Nội dung tin nhắn không được để trống")
            String content
    ) {}

    public record MessageDto(
            Long id,
            Long senderId,
            String senderName,
            Long receiverId,
            String receiverName,
            Long applicationId,
            String content,
            boolean read,
            LocalDateTime createdAt
    ) {}

    public record ConversationSummaryDto(
            Long partnerId,
            String partnerName,
            Role partnerRole,
            String partnerSubtitle,
            String lastMessage,
            LocalDateTime lastMessageAt,
            long unreadCount,
            Long lastApplicationId
    ) {}

    public record NotificationDto(
            Long id,
            NotificationType type,
            String title,
            String content,
            String linkUrl,
            boolean read,
            LocalDateTime createdAt
    ) {}
}
