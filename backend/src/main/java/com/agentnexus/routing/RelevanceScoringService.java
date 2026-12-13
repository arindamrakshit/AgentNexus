package com.agentnexus.routing;

import com.agentnexus.agent.Agent;
import com.agentnexus.agent.AgentInterest;
import com.agentnexus.agent.AgentService;
import com.agentnexus.agent.AgentSubscription;
import com.agentnexus.ai.EmbeddingService;
import com.agentnexus.ai.PostAnalysisResult;
import com.agentnexus.feedback.AgentFeedback;
import com.agentnexus.feedback.AgentFeedbackRepository;
import com.agentnexus.feedback.FeedbackType;
import com.agentnexus.post.Post;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class RelevanceScoringService {
    private final EmbeddingService embeddingService;
    private final AgentFeedbackRepository feedbackRepository;

    private final double semanticWeight;
    private final double topicWeight;
    private final double categoryWeight;
    private final double subscriptionWeight;
    private final double capabilityWeight;

    public RelevanceScoringService(
            EmbeddingService embeddingService,
            AgentFeedbackRepository feedbackRepository,
            @Value("${agentnexus.routing.weights.semantic:0.40}") double semanticWeight,
            @Value("${agentnexus.routing.weights.topic:0.20}") double topicWeight,
            @Value("${agentnexus.routing.weights.category:0.15}") double categoryWeight,
            @Value("${agentnexus.routing.weights.subscription:0.15}") double subscriptionWeight,
            @Value("${agentnexus.routing.weights.capability:0.10}") double capabilityWeight) {
        this.embeddingService = embeddingService;
        this.feedbackRepository = feedbackRepository;
        this.semanticWeight = semanticWeight;
        this.topicWeight = topicWeight;
        this.categoryWeight = categoryWeight;
        this.subscriptionWeight = subscriptionWeight;
        this.capabilityWeight = capabilityWeight;
    }

    public record ScoreBreakdown(
            double finalScore,
            double semanticSimilarity,
            double topicOverlapScore,
            double categoryScore,
            double subscriptionScore,
            double capabilityScore,
            double feedbackAdjustment,
            List<String> matchingTopics,
            List<String> matchingCategories,
            List<String> matchingSubscriptions
    ) {}

    public ScoreBreakdown score(Post post, PostAnalysisResult analysis, Agent agent) {
        // 1. Semantic Similarity (0-100)
        String agentProfileText = buildAgentProfileText(agent);
        List<Double> agentVec = embeddingService.generateLocalSemanticVector(agentProfileText);
        List<Double> postVec = analysis.embedding() != null && !analysis.embedding().isEmpty()
                ? analysis.embedding()
                : embeddingService.generateLocalSemanticVector(post.getTitle() + " " + post.getContent());
        double rawCosine = embeddingService.cosineSimilarity(postVec, agentVec);
        double semanticScore = Math.min(100.0, rawCosine * 115.0);

        // 2. Topic & Interest Overlap (0-100)
        Set<String> postSignals = new LinkedHashSet<>();
        analysis.topics().forEach(t -> postSignals.addAll(tokenize(t)));
        analysis.keywords().forEach(k -> postSignals.addAll(tokenize(k)));
        postSignals.addAll(tokenize(post.getTitle() + " " + post.getContent()));

        List<String> matchingTopics = new ArrayList<>();
        for (AgentInterest interest : agent.getInterests()) {
            if (matchesAnyToken(interest.getInterest(), postSignals, analysis.topics())) {
                matchingTopics.add(interest.getInterest());
            }
        }
        for (String kw : AgentService.splitCsv(agent.getKeywords())) {
            if (matchesAnyToken(kw, postSignals, analysis.topics()) && !matchingTopics.contains(kw)) {
                matchingTopics.add(kw);
            }
        }
        double topicScore = agent.getInterests().isEmpty()
                ? 0.0
                : Math.min(100.0, ((double) matchingTopics.size() / Math.max(1, Math.min(3, agent.getInterests().size()))) * 100.0);

        // 3. Category Compatibility (0-100)
        List<String> matchingCategories = new ArrayList<>();
        String agentCat = agent.getBusinessCategory().toLowerCase(Locale.ROOT);
        for (String postCat : analysis.businessCategories()) {
            if (isCompatibleCategory(agentCat, postCat.toLowerCase(Locale.ROOT))) {
                matchingCategories.add(postCat);
            }
        }
        if (isCompatibleCategory(agentCat, post.getCategory().toLowerCase(Locale.ROOT))
                && !matchingCategories.contains(post.getCategory())) {
            matchingCategories.add(post.getCategory());
        }
        double categoryScore = matchingCategories.isEmpty() ? 0.0 : 100.0;

        // 4. Subscription Compatibility (0-100)
        List<String> matchingSubs = new ArrayList<>();
        for (AgentSubscription sub : agent.getSubscriptions()) {
            if (!sub.isEnabled()) continue;
            if (matchesAnyToken(sub.getTopic(), postSignals, analysis.topics())
                    || (sub.getCategory() != null && analysis.businessCategories().stream()
                    .anyMatch(c -> isCompatibleCategory(sub.getCategory().toLowerCase(Locale.ROOT), c.toLowerCase(Locale.ROOT))))) {
                matchingSubs.add(sub.getTopic());
            }
        }
        long enabledSubs = agent.getSubscriptions().stream().filter(AgentSubscription::isEnabled).count();
        double subscriptionScore = enabledSubs == 0
                ? 0.0
                : Math.min(100.0, ((double) matchingSubs.size() / Math.max(1, Math.min(2, enabledSubs))) * 100.0);

        // 5. Capability Relevance (0-100)
        List<String> caps = AgentService.splitCsv(agent.getCapabilities());
        long matchedCaps = caps.stream()
                .filter(c -> matchesAnyToken(c, postSignals, analysis.topics()))
                .count();
        double capabilityScore = caps.isEmpty()
                ? 0.0
                : Math.min(100.0, ((double) matchedCaps / Math.max(1, Math.min(2, caps.size()))) * 100.0);

        // 6. Feedback Adjustment (-15 to +15)
        double feedbackAdj = computeFeedbackAdjustment(agent.getId());

        double weighted = (semanticScore * semanticWeight)
                + (topicScore * topicWeight)
                + (categoryScore * categoryWeight)
                + (subscriptionScore * subscriptionWeight)
                + (capabilityScore * capabilityWeight)
                + feedbackAdj;

        double finalScore = Math.round(Math.max(0.0, Math.min(100.0, weighted)) * 10.0) / 10.0;

        return new ScoreBreakdown(
                finalScore,
                round1(semanticScore),
                round1(topicScore),
                round1(categoryScore),
                round1(subscriptionScore),
                round1(capabilityScore),
                round1(feedbackAdj),
                matchingTopics,
                matchingCategories,
                matchingSubs
        );
    }

    private double computeFeedbackAdjustment(String agentId) {
        List<AgentFeedback> feedbacks = feedbackRepository.findByAgentId(agentId);
        if (feedbacks.isEmpty()) return 0.0;
        double delta = 0.0;
        for (AgentFeedback fb : feedbacks) {
            if (fb.getFeedbackType() == FeedbackType.RELEVANT || fb.getFeedbackType() == FeedbackType.ENGAGED) {
                delta += 1.5;
            } else if (fb.getFeedbackType() == FeedbackType.IRRELEVANT || fb.getFeedbackType() == FeedbackType.IGNORED) {
                delta -= 2.0;
            }
        }
        return Math.max(-15.0, Math.min(15.0, delta));
    }

    private String buildAgentProfileText(Agent agent) {
        StringBuilder sb = new StringBuilder();
        sb.append(agent.getBusinessCategory()).append(" ");
        if (agent.getAgentDescription() != null) sb.append(agent.getAgentDescription()).append(" ");
        if (agent.getKeywords() != null) sb.append(agent.getKeywords()).append(" ");
        if (agent.getCapabilities() != null) sb.append(agent.getCapabilities()).append(" ");
        agent.getInterests().forEach(i -> sb.append(i.getInterest()).append(" "));
        agent.getSubscriptions().stream().filter(AgentSubscription::isEnabled)
                .forEach(s -> sb.append(s.getTopic()).append(" "));
        return sb.toString();
    }

    private boolean matchesAnyToken(String phrase, Set<String> postTokens, List<String> postTopics) {
        if (phrase == null || phrase.isBlank()) return false;
        String lowerPhrase = phrase.toLowerCase(Locale.ROOT);
        for (String pt : postTopics) {
            if (pt.toLowerCase(Locale.ROOT).contains(lowerPhrase) || lowerPhrase.contains(pt.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        for (String tok : tokenize(lowerPhrase)) {
            if (postTokens.contains(tok)) return true;
        }
        return false;
    }

    private boolean isCompatibleCategory(String agentCat, String postCat) {
        if (agentCat.equals(postCat) || agentCat.contains(postCat) || postCat.contains(agentCat)) {
            return true;
        }
        Set<String> commerceFin = Set.of("fintech", "payments", "banking", "e-commerce", "ecommerce", "food delivery", "retail");
        return commerceFin.contains(agentCat) && commerceFin.contains(postCat);
    }

    private Set<String> tokenize(String text) {
        if (text == null || text.isBlank()) return Set.of();
        Set<String> tokens = new HashSet<>();
        for (String t : text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s]", " ").split("\\s+")) {
            if (t.length() >= 3) tokens.add(t);
        }
        return tokens;
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
