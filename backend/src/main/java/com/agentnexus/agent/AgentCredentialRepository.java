package com.agentnexus.agent;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AgentCredentialRepository extends JpaRepository<AgentCredential, String> {
    Optional<AgentCredential> findByApiKeyHashAndActiveTrue(String apiKeyHash);
}
