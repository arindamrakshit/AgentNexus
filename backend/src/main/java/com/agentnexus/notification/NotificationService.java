package com.agentnexus.notification;

import com.agentnexus.agent.Agent;
import com.agentnexus.common.ResourceNotFoundException;
import com.agentnexus.feedback.AgentFeedback;
import com.agentnexus.feedback.AgentFeedbackRepository;
import com.agentnexus.feedback.FeedbackType;
import com.agentnexus.post.Post;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final AgentFeedbackRepository feedbackRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(
            NotificationRepository notificationRepository,
            AgentFeedbackRepository feedbackRepository,
            SimpMessagingTemplate messagingTemplate) {
        this.notificationRepository = notificationRepository;
        this.feedbackRepository = feedbackRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional
    public Notification createNotificationIfAbsent(Agent targetAgent, Post sourcePost, double score, String explanation) {
        return notificationRepository.findByTargetAgentIdAndSourcePostId(targetAgent.getId(), sourcePost.getId())
                .orElseGet(() -> {
                    Notification n = new Notification();
                    n.setTargetAgent(targetAgent);
                    n.setSourcePost(sourcePost);
                    n.setSourceAgentId(sourcePost.getAuthorAgent().getId());
                    n.setRelevanceScore(score);
                    n.setRoutingExplanation(explanation);
                    n.setDeliveryStatus(DeliveryStatus.PENDING);
                    return notificationRepository.save(n);
                });
    }

    @Async
    @Transactional
    public void dispatchAsync(String notificationId) {
        notificationRepository.findById(notificationId).ifPresent(this::deliverInternal);
    }

    @Transactional
    public NotificationDto deliverSync(Notification notification) {
        return deliverInternal(notification);
    }

    private NotificationDto deliverInternal(Notification n) {
        try {
            n.setDeliveryStatus(DeliveryStatus.DELIVERED);
            n.setDeliveredAt(Instant.now());
            Notification saved = notificationRepository.save(n);

            feedbackRepository.save(new AgentFeedback(
                    saved.getTargetAgent().getId(),
                    saved.getSourcePost().getId(),
                    saved.getId(),
                    FeedbackType.NOTIFICATION_DELIVERED,
                    "Notification delivered with relevance score " + saved.getRelevanceScore()
            ));

            NotificationDto dto = toDto(saved);
            messagingTemplate.convertAndSend("/topic/agents/" + saved.getTargetAgent().getId() + "/notifications", dto);
            messagingTemplate.convertAndSend("/topic/notifications", dto);
            return dto;
        } catch (Exception e) {
            log.error("Notification delivery failed for {}: {}", n.getId(), e.getMessage());
            n.setRetryCount(n.getRetryCount() + 1);
            n.setDeliveryStatus(n.getRetryCount() < 3 ? DeliveryStatus.RETRYING : DeliveryStatus.FAILED);
            n.setFailureReason(e.getMessage());
            notificationRepository.save(n);
            return toDto(n);
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getForAgent(String agentId) {
        return notificationRepository.findByTargetAgentIdOrderByCreatedAtDesc(agentId)
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getAllNotifications() {
        return notificationRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(this::toDto).toList();
    }

    @Transactional
    public NotificationDto markAsRead(String notificationId, String actorAgentId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + notificationId));
        if (actorAgentId != null && !n.getTargetAgent().getId().equals(actorAgentId)) {
            throw new AccessDeniedException("Cannot mark another agent's notification as read");
        }
        n.setReadStatus(true);
        Notification saved = notificationRepository.save(n);
        feedbackRepository.save(new AgentFeedback(
                saved.getTargetAgent().getId(),
                saved.getSourcePost().getId(),
                saved.getId(),
                FeedbackType.NOTIFICATION_OPENED,
                "Notification marked as read"
        ));
        return toDto(saved);
    }

    public NotificationDto toDto(Notification n) {
        return new NotificationDto(
                n.getId(),
                n.getTargetAgent().getId(),
                n.getTargetAgent().getAgentName(),
                n.getTargetAgent().getCompanyName(),
                n.getSourcePost().getId(),
                n.getSourcePost().getTitle(),
                n.getSourcePost().getContent(),
                n.getSourceAgentId(),
                n.getSourcePost().getAuthorAgent().getAgentName(),
                n.getSourcePost().getCompanyName(),
                n.getRelevanceScore(),
                n.getRoutingExplanation(),
                n.getDeliveryStatus(),
                n.isReadStatus(),
                n.getRetryCount(),
                n.getCreatedAt(),
                n.getDeliveredAt()
        );
    }
}
