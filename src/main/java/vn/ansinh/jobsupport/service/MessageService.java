package vn.ansinh.jobsupport.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.ansinh.jobsupport.common.BusinessException;
import vn.ansinh.jobsupport.common.ResourceNotFoundException;
import vn.ansinh.jobsupport.dto.CommunicationDtos.ConversationSummaryDto;
import vn.ansinh.jobsupport.dto.CommunicationDtos.MessageDto;
import vn.ansinh.jobsupport.dto.CommunicationDtos.SendMessageRequest;
import vn.ansinh.jobsupport.entity.Application;
import vn.ansinh.jobsupport.entity.Message;
import vn.ansinh.jobsupport.entity.User;
import vn.ansinh.jobsupport.entity.enums.NotificationType;
import vn.ansinh.jobsupport.entity.enums.Role;
import vn.ansinh.jobsupport.repository.ApplicationRepository;
import vn.ansinh.jobsupport.repository.EmployerProfileRepository;
import vn.ansinh.jobsupport.repository.MessageRepository;
import vn.ansinh.jobsupport.repository.UserRepository;

import java.util.*;

@Service
public class MessageService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final EmployerProfileRepository employerProfileRepository;
    private final ApplicationRepository applicationRepository;
    private final NotificationService notificationService;

    public MessageService(MessageRepository messageRepository,
                          UserRepository userRepository,
                          EmployerProfileRepository employerProfileRepository,
                          ApplicationRepository applicationRepository,
                          NotificationService notificationService) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.employerProfileRepository = employerProfileRepository;
        this.applicationRepository = applicationRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<ConversationSummaryDto> getConversations(Long userId) {
        List<Message> all = messageRepository.findAllForUser(userId);
        Map<Long, List<Message>> byPartner = new LinkedHashMap<>();

        for (Message m : all) {
            User partner = m.getSender().getId().equals(userId) ? m.getReceiver() : m.getSender();
            byPartner.computeIfAbsent(partner.getId(), k -> new ArrayList<>()).add(m);
        }

        List<ConversationSummaryDto> summaries = new ArrayList<>();
        for (Map.Entry<Long, List<Message>> entry : byPartner.entrySet()) {
            List<Message> msgs = entry.getValue();
            Message latest = msgs.get(0);
            User partner = latest.getSender().getId().equals(userId) ? latest.getReceiver() : latest.getSender();
            long unread = msgs.stream()
                    .filter(m -> m.getReceiver().getId().equals(userId) && !m.isRead())
                    .count();
            String subtitle = resolvePartnerSubtitle(partner);
            summaries.add(new ConversationSummaryDto(
                    partner.getId(),
                    partner.getFullName(),
                    partner.getRole(),
                    subtitle,
                    latest.getContent(),
                    latest.getCreatedAt(),
                    unread,
                    latest.getApplication() != null ? latest.getApplication().getId() : null
            ));
        }
        return summaries;
    }

    @Transactional
    public List<MessageDto> getMessagesWith(Long userId, Long partnerUserId) {
        if (!userRepository.existsById(partnerUserId)) {
            throw new ResourceNotFoundException("Không tìm thấy người dùng để nhắn tin.");
        }
        messageRepository.markConversationRead(partnerUserId, userId);
        return messageRepository.findConversation(userId, partnerUserId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public MessageDto sendMessage(Long senderId, SendMessageRequest req) {
        if (senderId.equals(req.receiverId())) {
            throw new BusinessException("Không thể tự gửi tin nhắn cho chính mình.");
        }
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người gửi."));
        User receiver = userRepository.findById(req.receiverId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người nhận."));

        Application app = null;
        if (req.applicationId() != null) {
            app = applicationRepository.findById(req.applicationId()).orElse(null);
        }

        Message msg = new Message();
        msg.setSender(sender);
        msg.setReceiver(receiver);
        msg.setApplication(app);
        msg.setContent(req.content().trim());
        msg.setRead(false);
        Message saved = messageRepository.save(msg);

        String targetLink = receiver.getRole() == Role.EMPLOYER ? "/employer.html#messages" : "/seeker.html#messages";
        String preview = saved.getContent().length() > 100
                ? saved.getContent().substring(0, 100) + "..."
                : saved.getContent();
        notificationService.notifyUser(
                receiver,
                NotificationType.NEW_MESSAGE,
                "Tin nhắn mới từ " + sender.getFullName(),
                preview,
                targetLink
        );
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public long getUnreadMessagesCount(Long userId) {
        return messageRepository.countByReceiverIdAndReadFalse(userId);
    }

    private String resolvePartnerSubtitle(User partner) {
        if (partner.getRole() == Role.EMPLOYER) {
            return employerProfileRepository.findDetailedByUserId(partner.getId())
                    .map(ep -> ep.getCompanyName())
                    .orElse("Nhà tuyển dụng");
        }
        return partner.getRole().getLabel();
    }

    private MessageDto toDto(Message m) {
        return new MessageDto(
                m.getId(),
                m.getSender().getId(),
                m.getSender().getFullName(),
                m.getReceiver().getId(),
                m.getReceiver().getFullName(),
                m.getApplication() != null ? m.getApplication().getId() : null,
                m.getContent(),
                m.isRead(),
                m.getCreatedAt()
        );
    }
}
