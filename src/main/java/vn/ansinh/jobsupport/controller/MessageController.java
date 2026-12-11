package vn.ansinh.jobsupport.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.ansinh.jobsupport.common.ApiResponse;
import vn.ansinh.jobsupport.dto.CommunicationDtos.ConversationSummaryDto;
import vn.ansinh.jobsupport.dto.CommunicationDtos.MessageDto;
import vn.ansinh.jobsupport.dto.CommunicationDtos.SendMessageRequest;
import vn.ansinh.jobsupport.security.CustomUserDetails;
import vn.ansinh.jobsupport.service.MessageService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @GetMapping("/conversations")
    public ResponseEntity<ApiResponse<List<ConversationSummaryDto>>> conversations(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(ApiResponse.ok(messageService.getConversations(user.getId())));
    }

    @GetMapping("/with/{partnerUserId}")
    public ResponseEntity<ApiResponse<List<MessageDto>>> thread(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long partnerUserId) {
        return ResponseEntity.ok(ApiResponse.ok(messageService.getMessagesWith(user.getId(), partnerUserId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<MessageDto>> send(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody SendMessageRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Đã gửi tin nhắn.", messageService.sendMessage(user.getId(), req)));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> unreadCount(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(ApiResponse.ok(Map.of("unreadCount", messageService.getUnreadMessagesCount(user.getId()))));
    }
}
