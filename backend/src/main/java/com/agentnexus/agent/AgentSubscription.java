package com.agentnexus.agent;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "agent_subscriptions")
public class AgentSubscription {
    @Id
    @Column(length = 36)
    private String id = UUID.randomUUID().toString();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_id", nullable = false)
    private Agent agent;

    @Column(nullable = false, length = 120)
    private String topic;

    @Column(length = 80)
    private String category;

    @Column(name = "min_relevance_threshold", nullable = false)
    private int minRelevanceThreshold = 60;

    @Column(nullable = false)
    private boolean enabled = true;

    public AgentSubscription() {}

    public AgentSubscription(Agent agent, String topic, String category, int minRelevanceThreshold) {
        this.agent = agent;
        this.topic = topic;
        this.category = category;
        this.minRelevanceThreshold = minRelevanceThreshold;
    }

    public String getId() { return id; }
    public Agent getAgent() { return agent; }
    public void setAgent(Agent agent) { this.agent = agent; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public int getMinRelevanceThreshold() { return minRelevanceThreshold; }
    public void setMinRelevanceThreshold(int minRelevanceThreshold) { this.minRelevanceThreshold = minRelevanceThreshold; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
}
