package com.agentnexus.notification;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, String> {
    List<Notification> findByTargetAgentIdOrderByCreatedAtDesc(String targetAgentId);
    List<Notification> findAllByOrderByCreatedAtDesc();
    Optional<Notification> findByTargetAgentIdAndSourcePostId(String targetAgentId, String sourcePostId);
    boolean existsByTargetAgentIdAndSourcePostId(String targetAgentId, String sourcePostId);
    long countByReadStatusFalse();
}
