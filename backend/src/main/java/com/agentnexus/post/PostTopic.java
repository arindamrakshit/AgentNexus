package com.agentnexus.post;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "post_topics")
public class PostTopic {
    @Id
    @Column(length = 36)
    private String id = UUID.randomUUID().toString();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    @Column(nullable = false, length = 120)
    private String topic;

    @Column(nullable = false)
    private double confidence = 1.0;

    public PostTopic() {}

    public PostTopic(Post post, String topic, double confidence) {
        this.post = post;
        this.topic = topic;
        this.confidence = confidence;
    }

    public String getId() { return id; }
    public Post getPost() { return post; }
    public String getTopic() { return topic; }
    public double getConfidence() { return confidence; }
}
