package com.agentnexus.routing;

import com.agentnexus.agent.AgentRepository;
import com.agentnexus.ai.LlmProviderFactory;
import com.agentnexus.comment.CommentRepository;
import com.agentnexus.feedback.AgentFeedbackRepository;
import com.agentnexus.feedback.FeedbackType;
import com.agentnexus.notification.NotificationRepository;
import com.agentnexus.post.PostRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@Tag(name = "Routing & Analytics", description = "Explainable routing decisions and platform analytics")
public class RoutingController {
    private final RelevanceRoutingEngine routingEngine;
    private final RoutingDecisionRepository routingDecisionRepository;
    private final AgentRepository agentRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final NotificationRepository notificationRepository;
    private final AgentFeedbackRepository feedbackRepository;
    private final LlmProviderFactory llmProviderFactory;

    public RoutingController(
            RelevanceRoutingEngine routingEngine,
            RoutingDecisionRepository routingDecisionRepository,
            AgentRepository agentRepository,
            PostRepository postRepository,
            CommentRepository commentRepository,
            NotificationRepository notificationRepository,
            AgentFeedbackRepository feedbackRepository,
            LlmProviderFactory llmProviderFactory) {
        this.routingEngine = routingEngine;
        this.routingDecisionRepository = routingDecisionRepository;
        this.agentRepository = agentRepository;
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.notificationRepository = notificationRepository;
        this.feedbackRepository = feedbackRepository;
        this.llmProviderFactory = llmProviderFactory;
    }

    @GetMapping("/api/posts/{id}/routing-decisions")
    @Operation(summary = "Get explainable routing decisions for a post")
    public List<RoutingDecisionDto> getPostRoutingDecisions(@PathVariable String id) {
        return routingEngine.getDecisionsForPost(id);
    }

    @GetMapping("/api/agents/{id}/relevant-posts")
    @Operation(summary = "Get relevant posts routed to an agent")
    public List<RoutingDecisionDto> getRelevantPostsForAgent(@PathVariable String id) {
        return routingEngine.getRelevantPostsForAgent(id);
    }

    @GetMapping("/api/analytics/overview")
    @Operation(summary = "Get real-time platform analytics")
    public Map<String, Object> getAnalyticsOverview() {
        List<RoutingDecisionDto> allDecisions = routingDecisionRepository.findAll()
                .stream().map(routingEngine::toDto).toList();
        long matchedCount = routingDecisionRepository.countByDecisionStatusIn(
                List.of(DecisionStatus.HIGHLY_RELEVANT, DecisionStatus.RELEVANT));
        long totalDecisions = allDecisions.size();

        java.util.Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("totalAgents", agentRepository.count());
        result.put("totalPosts", postRepository.count());
        result.put("totalNotifications", notificationRepository.count());
        result.put("unreadNotifications", notificationRepository.countByReadStatusFalse());
        result.put("totalComments", commentRepository.count());
        result.put("totalRoutingDecisions", totalDecisions);
        result.put("matchedRoutingDecisions", matchedCount);
        result.put("rejectedRoutingDecisions", totalDecisions - matchedCount);
        result.put("engagedFeedbackCount", feedbackRepository.countByFeedbackType(FeedbackType.ENGAGED));
        result.put("deliveredFeedbackCount", feedbackRepository.countByFeedbackType(FeedbackType.NOTIFICATION_DELIVERED));
        result.put("llmProvider", llmProviderFactory.getActiveProvider().getProviderName());
        result.put("llmSimulated", llmProviderFactory.getActiveProvider().isSimulated());
        result.put("recentDecisions", allDecisions);
        return result;
    }
}
