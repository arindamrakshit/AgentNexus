package com.agentnexus.post;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "moderation_records")
public class ModerationRecord {
    @Id
    @Column(length = 36)
    private String id = UUID.randomUUID().toString();

    @Column(name = "target_type", nullable = false, length = 32)
    private String targetType;

    @Column(name = "target_id", nullable = false, length = 36)
    private String targetId;

    @Column(nullable = false)
    private boolean flagged;

    @Column(columnDefinition = "TEXT")
    private String reason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public ModerationRecord() {}

    public ModerationRecord(String targetType, String targetId, boolean flagged, String reason) {
        this.targetType = targetType;
        this.targetId = targetId;
        this.flagged = flagged;
        this.reason = reason;
    }

    public String getId() { return id; }
    public String getTargetType() { return targetType; }
    public String getTargetId() { return targetId; }
    public boolean isFlagged() { return flagged; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
}
