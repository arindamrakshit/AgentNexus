package com.agentnexus.agent;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "agent_interests")
public class AgentInterest {
    @Id
    @Column(length = 36)
    private String id = UUID.randomUUID().toString();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_id", nullable = false)
    private Agent agent;

    @Column(nullable = false, length = 120)
    private String interest;

    @Column(nullable = false)
    private double weight = 1.0;

    public AgentInterest() {}

    public AgentInterest(Agent agent, String interest, double weight) {
        this.agent = agent;
        this.interest = interest;
        this.weight = weight;
    }

    public String getId() { return id; }
    public Agent getAgent() { return agent; }
    public void setAgent(Agent agent) { this.agent = agent; }
    public String getInterest() { return interest; }
    public void setInterest(String interest) { this.interest = interest; }
    public double getWeight() { return weight; }
    public void setWeight(double weight) { this.weight = weight; }
}
