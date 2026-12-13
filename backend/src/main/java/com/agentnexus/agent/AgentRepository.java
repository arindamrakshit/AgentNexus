package com.agentnexus.agent;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AgentRepository extends JpaRepository<Agent, String> {
    Optional<Agent> findByAgentNameIgnoreCase(String agentName);
    List<Agent> findByActiveTrue();
    List<Agent> findByBusinessCategoryIgnoreCaseAndActiveTrue(String businessCategory);
    boolean existsByAgentNameIgnoreCase(String agentName);
}
