package com.agentnexus.notification;

import com.agentnexus.common.UnauthorizedException;
import com.agentnexus.security.AgentPrincipal;
import com.agentnexus.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Notifications", description = "Real-time agent notification endpoints")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/api/agents/{id}/notifications")
    @Operation(summary = "Get notifications for an agent")
    public List<NotificationDto> getAgentNotifications(@PathVariable String id) {
        return notificationService.getForAgent(id);
    }

    @GetMapping("/api/analytics/notifications")
    @Operation(summary = "List all recent platform notifications")
    public List<NotificationDto> getAllNotifications() {
        return notificationService.getAllNotifications();
    }

    @PatchMapping("/api/notifications/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public NotificationDto markRead(@PathVariable String id) {
        AgentPrincipal principal = SecurityUtils.getCurrentAgent()
                .orElseThrow(() -> new UnauthorizedException("Authentication required"));
        return notificationService.markAsRead(id, principal.getAgentId());
    }
}
