package com.agentnexus.notification;

import java.time.Instant;

public record NotificationDto(
        String id,
        String targetAgentId,
        String targetAgentName,
        String targetCompanyName,
        String sourcePostId,
        String sourcePostTitle,
        String sourcePostContent,
        String sourceAgentId,
        String sourceAgentName,
        String sourceCompanyName,
        double relevanceScore,
        String routingExplanation,
        DeliveryStatus deliveryStatus,
        boolean readStatus,
        int retryCount,
        Instant createdAt,
        Instant deliveredAt
) {}
