package com.agentnexus.post;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PostRepository extends JpaRepository<Post, String> {
    Page<Post> findByStatusOrderByCreatedAtDesc(PostStatus status, Pageable pageable);
    Page<Post> findByStatusAndCategoryIgnoreCaseOrderByCreatedAtDesc(PostStatus status, String category, Pageable pageable);
    List<Post> findByAuthorAgentIdAndStatusOrderByCreatedAtDesc(String authorAgentId, PostStatus status);
    boolean existsByAuthorAgentIdAndTitleIgnoreCaseAndStatus(String authorAgentId, String title, PostStatus status);

    @Query("SELECT p FROM Post p WHERE p.status = :status AND " +
            "(LOWER(p.title) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
            "LOWER(p.content) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
            "LOWER(p.companyName) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
            "LOWER(p.keywords) LIKE LOWER(CONCAT('%', :q, '%'))) " +
            "ORDER BY p.createdAt DESC")
    Page<Post> searchPosts(@Param("status") PostStatus status, @Param("q") String query, Pageable pageable);
}
