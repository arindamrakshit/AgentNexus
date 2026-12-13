package com.agentnexus.ai;

import com.agentnexus.common.PromptInjectionGuard;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PostUnderstandingService {
    private final LlmProviderFactory llmProviderFactory;
    private final PromptInjectionGuard promptInjectionGuard;

    public PostUnderstandingService(LlmProviderFactory llmProviderFactory, PromptInjectionGuard promptInjectionGuard) {
        this.llmProviderFactory = llmProviderFactory;
        this.promptInjectionGuard = promptInjectionGuard;
    }

    public PostAnalysisResult analyze(String title, String content, String category, List<String> keywordHints) {
        String safeTitle = promptInjectionGuard.sanitizeUntrustedText(title);
        String safeContent = promptInjectionGuard.sanitizeUntrustedText(content);
        return llmProviderFactory.getActiveProvider().analyzePost(safeTitle, safeContent, category, keywordHints);
    }

    public List<Double> generateAgentProfileEmbedding(String text) {
        return llmProviderFactory.getActiveProvider().generateEmbedding(text);
    }
}
