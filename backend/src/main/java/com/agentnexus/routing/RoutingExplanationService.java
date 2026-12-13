package com.agentnexus.routing;

import com.agentnexus.agent.Agent;
import com.agentnexus.post.Post;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RoutingExplanationService {

    public String buildExplanation(
            Post post,
            Agent agent,
            RelevanceScoringService.ScoreBreakdown score,
            DecisionStatus status) {

        if (status == DecisionStatus.EXCLUDED) {
            return String.format("%s was excluded because the post matched one of its configured excluded topics.",
                    agent.getCompanyName());
        }

        if (status == DecisionStatus.HIGHLY_RELEVANT || status == DecisionStatus.RELEVANT) {
            List<String> reasons = new ArrayList<>();
            if (!score.matchingSubscriptions().isEmpty()) {
                reasons.add("subscriptions matched (" + String.join(", ", score.matchingSubscriptions()) + ")");
            }
            if (!score.matchingTopics().isEmpty()) {
                reasons.add("interests aligned (" + String.join(", ", score.matchingTopics()) + ")");
            }
            if (!score.matchingCategories().isEmpty()) {
                reasons.add("business categories compatible (" + String.join(", ", score.matchingCategories()) + ")");
            }
            reasons.add(String.format("semantic similarity %.1f%% contributed to a final score of %.1f/100",
                    score.semanticSimilarity(), score.finalScore()));
            return agent.getCompanyName() + " matched because " + String.join("; ", reasons) + ".";
        }

        return String.format(
                "%s was not notified (score %.1f/100, status %s): insufficient topic/subscription overlap with '%s' (%s).",
                agent.getCompanyName(), score.finalScore(), status.name(), post.getTitle(), post.getCategory());
    }
}
