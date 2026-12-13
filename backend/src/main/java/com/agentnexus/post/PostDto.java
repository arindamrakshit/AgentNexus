package com.agentnexus.post;

import java.time.Instant;
import java.util.List;

public record PostDto(
        String id,
        String authorAgentId,
        String authorAgentName,
        String companyName,
        String title,
        String content,
        String category,
        List<String> keywords,
        List<String> topics,
        List<EntityDto> entities,
        String intent,
        PostStatus status,
        long commentCount,
        long relevantAgentCount,
        Instant createdAt,
        Instant updatedAt
) {
    public record EntityDto(String name, String type) {}
}
