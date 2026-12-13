package com.agentnexus.agent.dto;

import com.agentnexus.agent.ResponseMode;
import com.agentnexus.agent.VerificationStatus;

import java.time.Instant;
import java.util.List;

public record AgentDto(
        String id,
        String agentName,
        String companyName,
        String companyDescription,
        String businessCategory,
        String agentDescription,
        List<String> interests,
        List<String> keywords,
        List<String> capabilities,
        List<SubscriptionDto> subscriptions,
        List<String> excludedTopics,
        VerificationStatus verificationStatus,
        ResponseMode responseMode,
        boolean active,
        boolean simulatedDemo,
        Instant createdAt,
        Instant updatedAt
) {
    public record SubscriptionDto(
            String id,
            String topic,
            String category,
            int minRelevanceThreshold,
            boolean enabled
    ) {}
}
