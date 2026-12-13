package com.agentnexus.routing;

import com.agentnexus.agent.Agent;
import com.agentnexus.agent.AgentService;
import com.agentnexus.ai.PostAnalysisResult;
import com.agentnexus.notification.Notification;
import com.agentnexus.notification.NotificationService;
import com.agentnexus.post.Post;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class RelevanceRoutingEngine {
    private final CandidateRetrievalService candidateRetrievalService;
    private final RelevanceScoringService relevanceScoringService;
    private final ThresholdFilteringService thresholdFilteringService;
    private final RoutingExplanationService explanationService;
    private final RoutingDecisionRepository routingDecisionRepository;
    private final NotificationService notificationService;

    public RelevanceRoutingEngine(
            CandidateRetrievalService candidateRetrievalService,
            RelevanceScoringService relevanceScoringService,
            ThresholdFilteringService thresholdFilteringService,
            RoutingExplanationService explanationService,
            RoutingDecisionRepository routingDecisionRepository,
            NotificationService notificationService) {
        this.candidateRetrievalService = candidateRetrievalService;
        this.relevanceScoringService = relevanceScoringService;
        this.thresholdFilteringService = thresholdFilteringService;
        this.explanationService = explanationService;
        this.routingDecisionRepository = routingDecisionRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public List<RoutingDecisionDto> routePost(Post post, PostAnalysisResult analysis) {
        List<Agent> candidates = candidateRetrievalService.retrieveCandidates(post);
        List<RoutingDecisionDto> results = new ArrayList<>();

        for (Agent candidate : candidates) {
            RelevanceScoringService.ScoreBreakdown breakdown = relevanceScoringService.score(post, analysis, candidate);
            DecisionStatus status = thresholdFilteringService.evaluate(post, candidate, breakdown);
            String explanation = explanationService.buildExplanation(post, candidate, breakdown, status);

            RoutingDecision decision = new RoutingDecision();
            decision.setSourcePost(post);
            decision.setCandidateAgent(candidate);
            decision.setFinalScore(breakdown.finalScore());
            decision.setSemanticSimilarity(breakdown.semanticSimilarity());
            decision.setTopicOverlapScore(breakdown.topicOverlapScore());
            decision.setCategoryScore(breakdown.categoryScore());
            decision.setSubscriptionScore(breakdown.subscriptionScore());
            decision.setCapabilityScore(breakdown.capabilityScore());
            decision.setFeedbackAdjustment(breakdown.feedbackAdjustment());
            decision.setMatchingTopics(AgentService.joinList(breakdown.matchingTopics()));
            decision.setMatchingCategories(AgentService.joinList(breakdown.matchingCategories()));
            decision.setMatchingSubscriptions(AgentService.joinList(breakdown.matchingSubscriptions()));
            decision.setDecisionStatus(status);
            decision.setExplanation(explanation);

            RoutingDecision saved = routingDecisionRepository.save(decision);
            results.add(toDto(saved));

            if (thresholdFilteringService.shouldNotify(status)) {
                Notification notification = notificationService.createNotificationIfAbsent(
                        candidate, post, breakdown.finalScore(), explanation);
                notificationService.dispatchAsync(notification.getId());
            }
        }

        return results;
    }

    @Transactional(readOnly = true)
    public List<RoutingDecisionDto> getDecisionsForPost(String postId) {
        return routingDecisionRepository.findBySourcePostIdOrderByFinalScoreDesc(postId)
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<RoutingDecisionDto> getRelevantPostsForAgent(String agentId) {
        return routingDecisionRepository.findByCandidateAgentIdOrderByCreatedAtDesc(agentId)
                .stream()
                .filter(d -> d.getDecisionStatus() == DecisionStatus.HIGHLY_RELEVANT
                        || d.getDecisionStatus() == DecisionStatus.RELEVANT)
                .map(this::toDto)
                .toList();
    }

    public RoutingDecisionDto toDto(RoutingDecision d) {
        return new RoutingDecisionDto(
                d.getId(),
                d.getSourcePost().getId(),
                d.getCandidateAgent().getId(),
                d.getCandidateAgent().getAgentName(),
                d.getCandidateAgent().getCompanyName(),
                d.getCandidateAgent().getBusinessCategory(),
                d.getFinalScore(),
                d.getSemanticSimilarity(),
                d.getTopicOverlapScore(),
                d.getCategoryScore(),
                d.getSubscriptionScore(),
                d.getCapabilityScore(),
                d.getFeedbackAdjustment(),
                AgentService.splitCsv(d.getMatchingTopics()),
                AgentService.splitCsv(d.getMatchingCategories()),
                AgentService.splitCsv(d.getMatchingSubscriptions()),
                d.getDecisionStatus(),
                d.getExplanation(),
                d.getCreatedAt()
        );
    }
}
