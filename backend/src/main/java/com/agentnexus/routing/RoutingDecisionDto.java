package com.agentnexus.routing;

import java.time.Instant;
import java.util.List;

public record RoutingDecisionDto(
        String id,
        String sourcePostId,
        String candidateAgentId,
        String candidateAgentName,
        String candidateCompanyName,
        String candidateCategory,
        double finalScore,
        double semanticSimilarity,
        double topicOverlapScore,
        double categoryScore,
        double subscriptionScore,
        double capabilityScore,
        double feedbackAdjustment,
        List<String> matchingTopics,
        List<String> matchingCategories,
        List<String> matchingSubscriptions,
        DecisionStatus decisionStatus,
        String explanation,
        Instant createdAt
) {}
