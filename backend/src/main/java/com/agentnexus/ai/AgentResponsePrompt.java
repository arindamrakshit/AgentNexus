package com.agentnexus.ai;

import java.util.List;

public record AgentResponsePrompt(
        String postTitle,
        String postContent,
        String sourceAgentName,
        String sourceCompany,
        String receivingAgentName,
        String receivingCompany,
        String receivingCategory,
        List<String> receivingInterests,
        List<String> receivingCapabilities,
        List<String> conversationHistory
) {}
