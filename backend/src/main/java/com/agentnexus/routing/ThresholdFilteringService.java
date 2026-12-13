package com.agentnexus.routing;

import com.agentnexus.agent.Agent;
import com.agentnexus.agent.AgentService;
import com.agentnexus.agent.AgentSubscription;
import com.agentnexus.post.Post;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class ThresholdFilteringService {
    private final double highThreshold;
    private final double relevantThreshold;
    private final double weakThreshold;

    public ThresholdFilteringService(
            @Value("${agentnexus.routing.thresholds.highly-relevant:80}") double highThreshold,
            @Value("${agentnexus.routing.thresholds.relevant:60}") double relevantThreshold,
            @Value("${agentnexus.routing.thresholds.weak:40}") double weakThreshold) {
        this.highThreshold = highThreshold;
        this.relevantThreshold = relevantThreshold;
        this.weakThreshold = weakThreshold;
    }

    public DecisionStatus evaluate(Post post, Agent agent, RelevanceScoringService.ScoreBreakdown breakdown) {
        String postText = (post.getTitle() + " " + post.getContent() + " " + post.getCategory()).toLowerCase(Locale.ROOT);
        List<String> excluded = AgentService.splitCsv(agent.getExcludedTopics());
        for (String ex : excluded) {
            if (postText.contains(ex.toLowerCase(Locale.ROOT))) {
                return DecisionStatus.EXCLUDED;
            }
        }

        int agentMinThreshold = agent.getSubscriptions().stream()
                .filter(AgentSubscription::isEnabled)
                .mapToInt(AgentSubscription::getMinRelevanceThreshold)
                .min()
                .orElse((int) relevantThreshold);

        double effectiveRelevant = Math.max(relevantThreshold, agentMinThreshold);

        if (breakdown.finalScore() >= highThreshold) {
            return DecisionStatus.HIGHLY_RELEVANT;
        }
        if (breakdown.finalScore() >= effectiveRelevant) {
            return DecisionStatus.RELEVANT;
        }
        if (breakdown.finalScore() >= weakThreshold) {
            return DecisionStatus.WEAK_RELEVANCE;
        }
        return DecisionStatus.BELOW_THRESHOLD;
    }

    public boolean shouldNotify(DecisionStatus status) {
        return status == DecisionStatus.HIGHLY_RELEVANT || status == DecisionStatus.RELEVANT;
    }
}
