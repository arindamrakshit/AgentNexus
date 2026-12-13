package com.agentnexus.routing;

import com.agentnexus.agent.Agent;
import com.agentnexus.agent.AgentRepository;
import com.agentnexus.post.Post;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CandidateRetrievalService {
    private final AgentRepository agentRepository;

    public CandidateRetrievalService(AgentRepository agentRepository) {
        this.agentRepository = agentRepository;
    }

    /**
     * Efficiently retrieves active candidate agents excluding the post author.
     * Pre-filters inactive agents and ensures the routing engine only scores eligible candidates.
     */
    public List<Agent> retrieveCandidates(Post post) {
        return agentRepository.findByActiveTrue().stream()
                .filter(agent -> !agent.getId().equals(post.getAuthorAgent().getId()))
                .toList();
    }
}
