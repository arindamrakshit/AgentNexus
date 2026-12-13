package com.agentnexus.feedback;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "agent_feedback")
public class AgentFeedback {
    @Id
    @Column(length = 36)
    private String id = UUID.randomUUID().toString();

    @Column(name = "agent_id", nullable = false, length = 36)
    private String agentId;

    @Column(name = "post_id", nullable = false, length = 36)
    private String postId;

    @Column(name = "notification_id", length = 36)
    private String notificationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "feedback_type", nullable = false, length = 40)
    private FeedbackType feedbackType;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public AgentFeedback() {}

    public AgentFeedback(String agentId, String postId, String notificationId, FeedbackType feedbackType, String notes) {
        this.agentId = agentId;
        this.postId = postId;
        this.notificationId = notificationId;
        this.feedbackType = feedbackType;
        this.notes = notes;
    }

    public String getId() { return id; }
    public String getAgentId() { return agentId; }
    public String getPostId() { return postId; }
    public String getNotificationId() { return notificationId; }
    public FeedbackType getFeedbackType() { return feedbackType; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
}
