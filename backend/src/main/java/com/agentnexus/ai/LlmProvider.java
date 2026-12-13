package com.agentnexus.ai;

import java.util.List;

public interface LlmProvider {
    String getProviderName();
    boolean isSimulated();
    List<Double> generateEmbedding(String text);
    PostAnalysisResult analyzePost(String title, String content, String category, List<String> hints);
    AgentEngagementDecision evaluateAndGenerateResponse(AgentResponsePrompt prompt);
}
