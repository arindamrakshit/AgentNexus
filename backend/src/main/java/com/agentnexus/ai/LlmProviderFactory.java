package com.agentnexus.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LlmProviderFactory {
    private final String providerMode;
    private final String apiKey;
    private final DeterministicDemoLlmProvider demoProvider;
    private final OpenAiCompatibleLlmProvider openAiProvider;

    public LlmProviderFactory(
            @Value("${agentnexus.llm.provider:demo}") String providerMode,
            @Value("${agentnexus.llm.api-key:}") String apiKey,
            DeterministicDemoLlmProvider demoProvider,
            OpenAiCompatibleLlmProvider openAiProvider) {
        this.providerMode = providerMode;
        this.apiKey = apiKey;
        this.demoProvider = demoProvider;
        this.openAiProvider = openAiProvider;
    }

    public LlmProvider getActiveProvider() {
        if ("openai".equalsIgnoreCase(providerMode) && apiKey != null && !apiKey.isBlank()) {
            return openAiProvider;
        }
        return demoProvider;
    }
}
