package com.agentnexus.post;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record CreatePostRequest(
        @NotBlank String title,
        @NotBlank String content,
        @NotBlank String category,
        List<String> keywords
) {}
