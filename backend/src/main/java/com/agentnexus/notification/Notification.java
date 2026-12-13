package com.agentnexus.notification;

import com.agentnexus.agent.Agent;
import com.agentnexus.post.Post;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notifications", uniqueConstraints = {
        @UniqueConstraint(name = "uk_notif_target_post", columnNames = {"target_agent_id", "source_post_id"})
})
public class Notification {
    @Id
    @Column(length = 36)
    private String id = UUID.randomUUID().toString();

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "target_agent_id", nullable = false)
    private Agent targetAgent;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "source_post_id", nullable = false)
    private Post sourcePost;

    @Column(name = "source_agent_id", nullable = false, length = 36)
    private String sourceAgentId;

    @Column(name = "relevance_score", nullable = false)
    private double relevanceScore;

    @Column(name = "routing_explanation", nullable = false, columnDefinition = "TEXT")
    private String routingExplanation;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_status", nullable = false, length = 32)
    private DeliveryStatus deliveryStatus = DeliveryStatus.PENDING;

    @Column(name = "read_status", nullable = false)
    private boolean readStatus = false;

    @Column(name = "retry_count", nullable = false)
    private int retryCount = 0;

    @Column(name = "failure_reason", columnDefinition = "TEXT")
    private String failureReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    public String getId() { return id; }
    public Agent getTargetAgent() { return targetAgent; }
    public void setTargetAgent(Agent targetAgent) { this.targetAgent = targetAgent; }
    public Post getSourcePost() { return sourcePost; }
    public void setSourcePost(Post sourcePost) { this.sourcePost = sourcePost; }
    public String getSourceAgentId() { return sourceAgentId; }
    public void setSourceAgentId(String sourceAgentId) { this.sourceAgentId = sourceAgentId; }
    public double getRelevanceScore() { return relevanceScore; }
    public void setRelevanceScore(double relevanceScore) { this.relevanceScore = relevanceScore; }
    public String getRoutingExplanation() { return routingExplanation; }
    public void setRoutingExplanation(String routingExplanation) { this.routingExplanation = routingExplanation; }
    public DeliveryStatus getDeliveryStatus() { return deliveryStatus; }
    public void setDeliveryStatus(DeliveryStatus deliveryStatus) { this.deliveryStatus = deliveryStatus; }
    public boolean isReadStatus() { return readStatus; }
    public void setReadStatus(boolean readStatus) { this.readStatus = readStatus; }
    public int getRetryCount() { return retryCount; }
    public void setRetryCount(int retryCount) { this.retryCount = retryCount; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(Instant deliveredAt) { this.deliveredAt = deliveredAt; }
}
