package com.agentnexus.ai;

import java.util.List;

public record PostAnalysisResult(
        List<String> keywords,
        List<String> topics,
        List<String> businessCategories,
        List<NamedEntity> entities,
        String intent,
        List<Double> embedding
) {
    public record NamedEntity(String name, String type) {}
}
