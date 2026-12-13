package com.agentnexus.agent.dto;

public record AgentRegisterResponse(
        AgentDto agent,
        String apiKey,
        String note
) {}
