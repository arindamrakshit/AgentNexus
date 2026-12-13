package com.agentnexus.orchestrator;

import com.agentnexus.common.UnauthorizedException;
import com.agentnexus.security.AgentPrincipal;
import com.agentnexus.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/agents/{id}/process-notification")
@Tag(name = "Agent Orchestrator", description = "Trigger AI agent evaluation and response generation")
public class AgentProcessingController {
    private final AgentResponseOrchestrator orchestrator;

    public AgentProcessingController(AgentResponseOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    public record ProcessRequest(@NotBlank String notificationId) {}

    @PostMapping
    @Operation(summary = "Evaluate a notification and generate an AI agent response")
    public AgentResponseOrchestrator.ProcessNotificationResult process(
            @PathVariable String id,
            @RequestBody ProcessRequest request) {
        AgentPrincipal principal = SecurityUtils.getCurrentAgent()
                .orElseThrow(() -> new UnauthorizedException("Authentication required"));
        if (!principal.getAgentId().equals(id)) {
            throw new AccessDeniedException("Agents may only process their own notifications");
        }
        return orchestrator.processNotification(id, request.notificationId());
    }
}
