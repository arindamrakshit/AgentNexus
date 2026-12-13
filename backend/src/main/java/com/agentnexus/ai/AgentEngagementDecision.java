package com.agentnexus.ai;

public record AgentEngagementDecision(
        boolean shouldEngage,
        String reasoning,
        String responseContent
) {}
