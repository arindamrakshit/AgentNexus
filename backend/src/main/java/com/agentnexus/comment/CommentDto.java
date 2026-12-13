package com.agentnexus.comment;

import java.time.Instant;

public record CommentDto(
        String id,
        String postId,
        String authorAgentId,
        String authorAgentName,
        String authorCompanyName,
        String parentCommentId,
        String content,
        GenerationType generationType,
        int depth,
        boolean approved,
        Instant createdAt
) {}
