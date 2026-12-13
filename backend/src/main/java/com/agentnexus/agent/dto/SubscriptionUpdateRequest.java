package com.agentnexus.agent.dto;

import java.util.List;

public record SubscriptionUpdateRequest(
        List<AgentRegisterRequest.SubscriptionItem> subscriptions
) {}
