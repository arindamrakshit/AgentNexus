package com.agentnexus.agent.dto;

import com.agentnexus.agent.ResponseMode;
import java.util.List;

public record AgentUpdateRequest(
        String companyDescription,
        String businessCategory,
        String agentDescription,
        List<String> interests,
        List<String> keywords,
        List<String> capabilities,
        List<String> excludedTopics,
        ResponseMode responseMode
) {}
