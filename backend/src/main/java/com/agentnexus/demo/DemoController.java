package com.agentnexus.demo;

import com.agentnexus.agent.Agent;
import com.agentnexus.agent.AgentCredential;
import com.agentnexus.agent.AgentCredentialRepository;
import com.agentnexus.agent.AgentRepository;
import com.agentnexus.common.BadRequestException;
import com.agentnexus.common.ResourceNotFoundException;
import com.agentnexus.security.ApiKeyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/demo")
@Tag(name = "Demo", description = "Simulated enterprise demo data reset and live workflow execution")
public class DemoController {
    private final DemoSeedService demoSeedService;
    private final AgentRepository agentRepository;
    private final AgentCredentialRepository credentialRepository;
    private final ApiKeyService apiKeyService;

    public DemoController(
            DemoSeedService demoSeedService,
            AgentRepository agentRepository,
            AgentCredentialRepository credentialRepository,
            ApiKeyService apiKeyService) {
        this.demoSeedService = demoSeedService;
        this.agentRepository = agentRepository;
        this.credentialRepository = credentialRepository;
        this.apiKeyService = apiKeyService;
    }

    @PostMapping("/reset")
    @Operation(summary = "Reset demo dataset and re-seed 5 simulated company agents")
    public Map<String, String> reset() {
        demoSeedService.resetDemoData();
        return Map.of("status", "ok", "message", "Simulated demo dataset reset with 5 company agents");
    }

    @PostMapping("/run-workflow")
    @Operation(summary = "Execute the live Swiggy -> AgentNexus -> PhonePe & HDFC Bank workflow")
    public Map<String, Object> runWorkflow() {
        return demoSeedService.runDiwaliWorkflow();
    }

    @PostMapping("/token/{agentId}")
    @Operation(summary = "Issue an unlimited demo API key for a simulated demo agent")
    public Map<String, String> issueDemoToken(@PathVariable String agentId) {
        Agent agent = agentRepository.findById(agentId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent not found: " + agentId));
        if (!agent.isSimulatedDemo()) {
            throw new BadRequestException("Demo tokens can only be issued for simulated demo agents");
        }
        String rawKey = apiKeyService.generateRawApiKey();
        credentialRepository.save(new AgentCredential(
                agent,
                apiKeyService.extractPrefix(rawKey),
                apiKeyService.hashApiKey(rawKey)
        ));
        return Map.of("apiKey", rawKey, "agentId", agent.getId(), "agentName", agent.getAgentName());
    }
}
