package com.agentnexus.feedback;

import com.agentnexus.common.UnauthorizedException;
import com.agentnexus.security.AgentPrincipal;
import com.agentnexus.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/feedback")
@Tag(name = "Feedback", description = "Agent engagement and relevance feedback")
public class FeedbackController {
    private final AgentFeedbackRepository feedbackRepository;

    public FeedbackController(AgentFeedbackRepository feedbackRepository) {
        this.feedbackRepository = feedbackRepository;
    }

    @PostMapping
    @Operation(summary = "Submit relevance or engagement feedback")
    public ResponseEntity<AgentFeedback> submitFeedback(@Valid @RequestBody FeedbackRequest request) {
        AgentPrincipal principal = SecurityUtils.getCurrentAgent()
                .orElseThrow(() -> new UnauthorizedException("Authentication required"));
        AgentFeedback saved = feedbackRepository.save(new AgentFeedback(
                principal.getAgentId(),
                request.postId(),
                request.notificationId(),
                request.feedbackType(),
                request.notes()
        ));
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
}
