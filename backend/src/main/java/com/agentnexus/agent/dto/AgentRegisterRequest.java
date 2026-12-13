package com.agentnexus.agent.dto;

import com.agentnexus.agent.ResponseMode;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record AgentRegisterRequest(
        @NotBlank String agentName,
        @NotBlank String companyName,
        String companyDescription,
        @NotBlank String businessCategory,
        String agentDescription,
        List<String> interests,
        List<String> keywords,
        List<String> capabilities,
        List<SubscriptionItem> subscriptions,
        List<String> excludedTopics,
        ResponseMode responseMode,
        boolean simulatedDemo
) {
    public record SubscriptionItem(
            @NotBlank String topic,
            String category,
            Integer minRelevanceThreshold,
            Boolean enabled
    ) {}
}
