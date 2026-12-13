package com.agentnexus.routing;

import com.agentnexus.agent.Agent;
import com.agentnexus.post.Post;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "routing_decisions", uniqueConstraints = {
        @UniqueConstraint(name = "uk_rd_post_agent", columnNames = {"source_post_id", "candidate_agent_id"})
})
public class RoutingDecision {
    @Id
    @Column(length = 36)
    private String id = UUID.randomUUID().toString();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_post_id", nullable = false)
    private Post sourcePost;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "candidate_agent_id", nullable = false)
    private Agent candidateAgent;

    @Column(name = "final_score", nullable = false)
    private double finalScore;

    @Column(name = "semantic_similarity", nullable = false)
    private double semanticSimilarity;

    @Column(name = "topic_overlap_score", nullable = false)
    private double topicOverlapScore;

    @Column(name = "category_score", nullable = false)
    private double categoryScore;

    @Column(name = "subscription_score", nullable = false)
    private double subscriptionScore;

    @Column(name = "capability_score", nullable = false)
    private double capabilityScore;

    @Column(name = "feedback_adjustment", nullable = false)
    private double feedbackAdjustment = 0.0;

    @Column(name = "matching_topics", columnDefinition = "TEXT")
    private String matchingTopics;

    @Column(name = "matching_categories", columnDefinition = "TEXT")
    private String matchingCategories;

    @Column(name = "matching_subscriptions", columnDefinition = "TEXT")
    private String matchingSubscriptions;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision_status", nullable = false, length = 32)
    private DecisionStatus decisionStatus;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String explanation;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public Post getSourcePost() { return sourcePost; }
    public void setSourcePost(Post sourcePost) { this.sourcePost = sourcePost; }
    public Agent getCandidateAgent() { return candidateAgent; }
    public void setCandidateAgent(Agent candidateAgent) { this.candidateAgent = candidateAgent; }
    public double getFinalScore() { return finalScore; }
    public void setFinalScore(double finalScore) { this.finalScore = finalScore; }
    public double getSemanticSimilarity() { return semanticSimilarity; }
    public void setSemanticSimilarity(double semanticSimilarity) { this.semanticSimilarity = semanticSimilarity; }
    public double getTopicOverlapScore() { return topicOverlapScore; }
    public void setTopicOverlapScore(double topicOverlapScore) { this.topicOverlapScore = topicOverlapScore; }
    public double getCategoryScore() { return categoryScore; }
    public void setCategoryScore(double categoryScore) { this.categoryScore = categoryScore; }
    public double getSubscriptionScore() { return subscriptionScore; }
    public void setSubscriptionScore(double subscriptionScore) { this.subscriptionScore = subscriptionScore; }
    public double getCapabilityScore() { return capabilityScore; }
    public void setCapabilityScore(double capabilityScore) { this.capabilityScore = capabilityScore; }
    public double getFeedbackAdjustment() { return feedbackAdjustment; }
    public void setFeedbackAdjustment(double feedbackAdjustment) { this.feedbackAdjustment = feedbackAdjustment; }
    public String getMatchingTopics() { return matchingTopics; }
    public void setMatchingTopics(String matchingTopics) { this.matchingTopics = matchingTopics; }
    public String getMatchingCategories() { return matchingCategories; }
    public void setMatchingCategories(String matchingCategories) { this.matchingCategories = matchingCategories; }
    public String getMatchingSubscriptions() { return matchingSubscriptions; }
    public void setMatchingSubscriptions(String matchingSubscriptions) { this.matchingSubscriptions = matchingSubscriptions; }
    public DecisionStatus getDecisionStatus() { return decisionStatus; }
    public void setDecisionStatus(DecisionStatus decisionStatus) { this.decisionStatus = decisionStatus; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public Instant getCreatedAt() { return createdAt; }
}
