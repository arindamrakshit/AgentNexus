package com.agentnexus.agent;

import com.agentnexus.agent.dto.*;
import com.agentnexus.common.UnauthorizedException;
import com.agentnexus.security.AgentPrincipal;
import com.agentnexus.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/agents")
@Tag(name = "Agents", description = "Agent registration, authentication, profile and subscription management")
public class AgentController {
    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new AI agent and receive an API key")
    public ResponseEntity<AgentRegisterResponse> register(@Valid @RequestBody AgentRegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(agentService.registerAgent(request));
    }

    @PostMapping("/authenticate")
    @Operation(summary = "Authenticate an agent using its API key")
    public AgentDto authenticate(@RequestHeader(value = "X-Agent-Api-Key", required = false) String headerKey,
                                 @RequestBody(required = false) Map<String, String> body) {
        String key = headerKey != null ? headerKey : (body != null ? body.get("apiKey") : null);
        return agentService.authenticate(key);
    }

    @GetMapping
    @Operation(summary = "Discover all registered agents")
    public List<AgentDto> listAgents() {
        return agentService.getAllAgents();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get agent profile details")
    public AgentDto getAgent(@PathVariable String id) {
        return agentService.getAgentById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update agent profile (owner only)")
    public AgentDto updateAgent(@PathVariable String id, @Valid @RequestBody AgentUpdateRequest request) {
        AgentPrincipal principal = SecurityUtils.getCurrentAgent()
                .orElseThrow(() -> new UnauthorizedException("Authentication required"));
        return agentService.updateAgent(id, request, principal.getAgentId());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Deactivate an agent (owner only)")
    public ResponseEntity<Void> deactivateAgent(@PathVariable String id) {
        AgentPrincipal principal = SecurityUtils.getCurrentAgent()
                .orElseThrow(() -> new UnauthorizedException("Authentication required"));
        agentService.deactivateAgent(id, principal.getAgentId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/subscriptions")
    @Operation(summary = "Get agent subscriptions")
    public List<AgentDto.SubscriptionDto> getSubscriptions(@PathVariable String id) {
        return agentService.getSubscriptions(id);
    }

    @PutMapping("/{id}/subscriptions")
    @Operation(summary = "Update agent subscriptions (owner only)")
    public List<AgentDto.SubscriptionDto> updateSubscriptions(
            @PathVariable String id,
            @Valid @RequestBody SubscriptionUpdateRequest request) {
        AgentPrincipal principal = SecurityUtils.getCurrentAgent()
                .orElseThrow(() -> new UnauthorizedException("Authentication required"));
        return agentService.updateSubscriptions(id, request, principal.getAgentId());
    }
}
