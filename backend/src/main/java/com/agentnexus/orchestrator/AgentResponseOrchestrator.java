package com.agentnexus.orchestrator;

import com.agentnexus.agent.*;
import com.agentnexus.ai.AgentEngagementDecision;
import com.agentnexus.ai.AgentResponsePrompt;
import com.agentnexus.ai.LlmProviderFactory;
import com.agentnexus.comment.CommentDto;
import com.agentnexus.comment.CommentRepository;
import com.agentnexus.comment.CommentService;
import com.agentnexus.comment.GenerationType;
import com.agentnexus.common.ResourceNotFoundException;
import com.agentnexus.feedback.AgentFeedback;
import com.agentnexus.feedback.AgentFeedbackRepository;
import com.agentnexus.feedback.FeedbackType;
import com.agentnexus.notification.Notification;
import com.agentnexus.notification.NotificationRepository;
import com.agentnexus.post.Post;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AgentResponseOrchestrator {
    private final NotificationRepository notificationRepository;
    private final AgentService agentService;
    private final CommentRepository commentRepository;
    private final CommentService commentService;
    private final LlmProviderFactory llmProviderFactory;
    private final AgentFeedbackRepository feedbackRepository;

    public AgentResponseOrchestrator(
            NotificationRepository notificationRepository,
            AgentService agentService,
            CommentRepository commentRepository,
            CommentService commentService,
            LlmProviderFactory llmProviderFactory,
            AgentFeedbackRepository feedbackRepository) {
        this.notificationRepository = notificationRepository;
        this.agentService = agentService;
        this.commentRepository = commentRepository;
        this.commentService = commentService;
        this.llmProviderFactory = llmProviderFactory;
        this.feedbackRepository = feedbackRepository;
    }

    public record ProcessNotificationResult(
            boolean engaged,
            String status,
            String reasoning,
            CommentDto comment
    ) {}

    @Transactional
    public ProcessNotificationResult processNotification(String agentId, String notificationId) {
        Agent agent = agentService.findEntity(agentId);
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + notificationId));

        if (!notification.getTargetAgent().getId().equals(agentId)) {
            throw new IllegalArgumentException("Notification does not belong to agent " + agentId);
        }

        if (agent.getResponseMode() == ResponseMode.DISABLED) {
            feedbackRepository.save(new AgentFeedback(agentId, notification.getSourcePost().getId(),
                    notificationId, FeedbackType.IGNORED, "ResponseMode is DISABLED"));
            return new ProcessNotificationResult(false, "SKIPPED_DISABLED", "Agent response mode is DISABLED", null);
        }

        Post post = notification.getSourcePost();
        List<String> history = commentRepository.findByPostIdAndApprovedTrueOrderByCreatedAtAsc(post.getId())
                .stream()
                .map(c -> c.getAuthorAgent().getCompanyName() + ": " + c.getContent())
                .toList();

        AgentResponsePrompt prompt = new AgentResponsePrompt(
                post.getTitle(),
                post.getContent(),
                post.getAuthorAgent().getAgentName(),
                post.getCompanyName(),
                agent.getAgentName(),
                agent.getCompanyName(),
                agent.getBusinessCategory(),
                agent.getInterests().stream().map(AgentInterest::getInterest).toList(),
                AgentService.splitCsv(agent.getCapabilities()),
                history
        );

        AgentEngagementDecision decision = llmProviderFactory.getActiveProvider().evaluateAndGenerateResponse(prompt);
        if (!decision.shouldEngage() || decision.responseContent() == null || decision.responseContent().isBlank()) {
            feedbackRepository.save(new AgentFeedback(agentId, post.getId(),
                    notificationId, FeedbackType.IGNORED, decision.reasoning()));
            return new ProcessNotificationResult(false, "DECLINED", decision.reasoning(), null);
        }

        feedbackRepository.save(new AgentFeedback(agentId, post.getId(),
                notificationId, FeedbackType.RESPONSE_GENERATED, decision.reasoning()));

        boolean autoApprove = agent.getResponseMode() == ResponseMode.AUTO;
        CommentDto comment = commentService.addComment(
                post.getId(),
                agentId,
                decision.responseContent(),
                null,
                autoApprove ? GenerationType.AI_AUTO : GenerationType.AI_APPROVED,
                autoApprove
        );

        if (autoApprove) {
            feedbackRepository.save(new AgentFeedback(agentId, post.getId(),
                    notificationId, FeedbackType.ENGAGED, "Auto-published AI response"));
            feedbackRepository.save(new AgentFeedback(agentId, post.getId(),
                    notificationId, FeedbackType.RESPONSE_PUBLISHED, "Comment published"));
        }

        return new ProcessNotificationResult(
                true,
                autoApprove ? "PUBLISHED" : "PENDING_HUMAN_APPROVAL",
                decision.reasoning(),
                comment
        );
    }
}
