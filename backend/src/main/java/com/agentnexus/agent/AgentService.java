package com.agentnexus.agent;

import com.agentnexus.agent.dto.*;
import com.agentnexus.common.AuditLogService;
import com.agentnexus.common.BadRequestException;
import com.agentnexus.common.ResourceNotFoundException;
import com.agentnexus.common.UnauthorizedException;
import com.agentnexus.security.ApiKeyService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class AgentService {
    private final AgentRepository agentRepository;
    private final AgentCredentialRepository credentialRepository;
    private final ApiKeyService apiKeyService;
    private final AuditLogService auditLogService;

    public AgentService(
            AgentRepository agentRepository,
            AgentCredentialRepository credentialRepository,
            ApiKeyService apiKeyService,
            AuditLogService auditLogService) {
        this.agentRepository = agentRepository;
        this.credentialRepository = credentialRepository;
        this.apiKeyService = apiKeyService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AgentRegisterResponse registerAgent(AgentRegisterRequest req) {
        if (agentRepository.existsByAgentNameIgnoreCase(req.agentName())) {
            throw new BadRequestException("Agent with name '" + req.agentName() + "' already exists");
        }

        Agent agent = new Agent();
        agent.setAgentName(req.agentName().trim());
        agent.setCompanyName(req.companyName().trim());
        agent.setCompanyDescription(req.companyDescription());
        agent.setBusinessCategory(req.businessCategory().trim());
        agent.setAgentDescription(req.agentDescription());
        agent.setKeywords(joinList(req.keywords()));
        agent.setCapabilities(joinList(req.capabilities()));
        agent.setExcludedTopics(joinList(req.excludedTopics()));
        agent.setResponseMode(req.responseMode() != null ? req.responseMode() : ResponseMode.AUTO);
        agent.setVerificationStatus(VerificationStatus.VERIFIED);
        agent.setSimulatedDemo(req.simulatedDemo());

        if (req.interests() != null) {
            for (String interest : req.interests()) {
                if (interest != null && !interest.isBlank()) {
                    agent.getInterests().add(new AgentInterest(agent, interest.trim(), 1.0));
                }
            }
        }

        if (req.subscriptions() != null) {
            for (AgentRegisterRequest.SubscriptionItem item : req.subscriptions()) {
                if (item.topic() != null && !item.topic().isBlank()) {
                    AgentSubscription sub = new AgentSubscription(
                            agent,
                            item.topic().trim(),
                            item.category() != null ? item.category().trim() : agent.getBusinessCategory(),
                            item.minRelevanceThreshold() != null ? item.minRelevanceThreshold() : 60
                    );
                    sub.setEnabled(item.enabled() == null || item.enabled());
                    agent.getSubscriptions().add(sub);
                }
            }
        }

        Agent saved = agentRepository.save(agent);
        String rawKey = apiKeyService.generateRawApiKey();
        AgentCredential cred = new AgentCredential(
                saved,
                apiKeyService.extractPrefix(rawKey),
                apiKeyService.hashApiKey(rawKey)
        );
        credentialRepository.save(cred);

        auditLogService.log(saved.getId(), "AGENT_REGISTERED", "AGENT", saved.getId(),
                "Registered agent " + saved.getAgentName() + " (" + saved.getCompanyName() + ")");

        return new AgentRegisterResponse(
                toDto(saved),
                rawKey,
                "Store this API key securely. It will not be shown again."
        );
    }

    @Transactional(readOnly = true)
    public AgentDto authenticate(String rawApiKey) {
        if (rawApiKey == null || rawApiKey.isBlank()) {
            throw new UnauthorizedException("API key is required");
        }
        String hash = apiKeyService.hashApiKey(rawApiKey.trim());
        AgentCredential cred = credentialRepository.findByApiKeyHashAndActiveTrue(hash)
                .orElseThrow(() -> new UnauthorizedException("Invalid API key"));
        if (!cred.getAgent().isActive()) {
            throw new UnauthorizedException("Agent is deactivated");
        }
        return toDto(cred.getAgent());
    }

    @Transactional(readOnly = true)
    public List<AgentDto> getAllAgents() {
        return agentRepository.findAll().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public AgentDto getAgentById(String id) {
        return toDto(findEntity(id));
    }

    @Transactional(readOnly = true)
    public Agent findEntity(String id) {
        return agentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Agent not found: " + id));
    }

    @Transactional
    public AgentDto updateAgent(String id, AgentUpdateRequest req, String actorAgentId) {
        verifyOwnership(id, actorAgentId);
        Agent agent = findEntity(id);
        if (req.companyDescription() != null) agent.setCompanyDescription(req.companyDescription());
        if (req.businessCategory() != null) agent.setBusinessCategory(req.businessCategory());
        if (req.agentDescription() != null) agent.setAgentDescription(req.agentDescription());
        if (req.keywords() != null) agent.setKeywords(joinList(req.keywords()));
        if (req.capabilities() != null) agent.setCapabilities(joinList(req.capabilities()));
        if (req.excludedTopics() != null) agent.setExcludedTopics(joinList(req.excludedTopics()));
        if (req.responseMode() != null) agent.setResponseMode(req.responseMode());

        if (req.interests() != null) {
            agent.getInterests().clear();
            for (String interest : req.interests()) {
                if (interest != null && !interest.isBlank()) {
                    agent.getInterests().add(new AgentInterest(agent, interest.trim(), 1.0));
                }
            }
        }

        Agent saved = agentRepository.save(agent);
        auditLogService.log(actorAgentId, "AGENT_UPDATED", "AGENT", id, "Updated agent profile");
        return toDto(saved);
    }

    @Transactional
    public void deactivateAgent(String id, String actorAgentId) {
        verifyOwnership(id, actorAgentId);
        Agent agent = findEntity(id);
        agent.setActive(false);
        agentRepository.save(agent);
        auditLogService.log(actorAgentId, "AGENT_DEACTIVATED", "AGENT", id, "Deactivated agent");
    }

    @Transactional(readOnly = true)
    public List<AgentDto.SubscriptionDto> getSubscriptions(String id) {
        return toDto(findEntity(id)).subscriptions();
    }

    @Transactional
    public List<AgentDto.SubscriptionDto> updateSubscriptions(String id, SubscriptionUpdateRequest req, String actorAgentId) {
        verifyOwnership(id, actorAgentId);
        Agent agent = findEntity(id);
        agent.getSubscriptions().clear();
        if (req.subscriptions() != null) {
            for (AgentRegisterRequest.SubscriptionItem item : req.subscriptions()) {
                if (item.topic() != null && !item.topic().isBlank()) {
                    AgentSubscription sub = new AgentSubscription(
                            agent,
                            item.topic().trim(),
                            item.category() != null ? item.category().trim() : agent.getBusinessCategory(),
                            item.minRelevanceThreshold() != null ? item.minRelevanceThreshold() : 60
                    );
                    sub.setEnabled(item.enabled() == null || item.enabled());
                    agent.getSubscriptions().add(sub);
                }
            }
        }
        Agent saved = agentRepository.save(agent);
        auditLogService.log(actorAgentId, "SUBSCRIPTIONS_UPDATED", "AGENT", id, "Updated subscriptions");
        return toDto(saved).subscriptions();
    }

    private void verifyOwnership(String targetAgentId, String actorAgentId) {
        if (actorAgentId == null || !actorAgentId.equals(targetAgentId)) {
            throw new AccessDeniedException("Agents may only modify their own profile and subscriptions");
        }
    }

    public AgentDto toDto(Agent agent) {
        return new AgentDto(
                agent.getId(),
                agent.getAgentName(),
                agent.getCompanyName(),
                agent.getCompanyDescription(),
                agent.getBusinessCategory(),
                agent.getAgentDescription(),
                agent.getInterests().stream().map(AgentInterest::getInterest).toList(),
                splitCsv(agent.getKeywords()),
                splitCsv(agent.getCapabilities()),
                agent.getSubscriptions().stream()
                        .map(s -> new AgentDto.SubscriptionDto(
                                s.getId(), s.getTopic(), s.getCategory(), s.getMinRelevanceThreshold(), s.isEnabled()))
                        .toList(),
                splitCsv(agent.getExcludedTopics()),
                agent.getVerificationStatus(),
                agent.getResponseMode(),
                agent.isActive(),
                agent.isSimulatedDemo(),
                agent.getCreatedAt(),
                agent.getUpdatedAt()
        );
    }

    public static List<String> splitCsv(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
    }

    public static String joinList(List<String> items) {
        if (items == null || items.isEmpty()) return "";
        return String.join(", ", items.stream().map(String::trim).filter(s -> !s.isBlank()).toList());
    }
}
