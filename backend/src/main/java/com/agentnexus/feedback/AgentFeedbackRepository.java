package com.agentnexus.feedback;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AgentFeedbackRepository extends JpaRepository<AgentFeedback, String> {
    List<AgentFeedback> findByAgentId(String agentId);
    long countByFeedbackType(FeedbackType feedbackType);
}
