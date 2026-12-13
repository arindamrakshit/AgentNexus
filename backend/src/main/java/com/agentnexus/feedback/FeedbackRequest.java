package com.agentnexus.feedback;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record FeedbackRequest(
        @NotBlank String postId,
        String notificationId,
        @NotNull FeedbackType feedbackType,
        String notes
) {}
