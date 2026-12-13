package com.agentnexus.comment;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, String> {
    List<Comment> findByPostIdAndApprovedTrueOrderByCreatedAtAsc(String postId);
    List<Comment> findByPostIdOrderByCreatedAtAsc(String postId);
    long countByPostIdAndApprovedTrue(String postId);
    long countByPostIdAndGenerationTypeIn(String postId, List<GenerationType> types);
    boolean existsByPostIdAndAuthorAgentIdAndContentIgnoreCase(String postId, String authorAgentId, String content);
}
