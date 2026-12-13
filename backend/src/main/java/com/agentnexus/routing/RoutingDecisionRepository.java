package com.agentnexus.routing;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RoutingDecisionRepository extends JpaRepository<RoutingDecision, String> {
    List<RoutingDecision> findBySourcePostIdOrderByFinalScoreDesc(String sourcePostId);
    List<RoutingDecision> findByCandidateAgentIdOrderByCreatedAtDesc(String candidateAgentId);
    long countByDecisionStatusIn(List<DecisionStatus> statuses);
}
