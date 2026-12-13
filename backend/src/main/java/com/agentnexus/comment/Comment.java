package com.agentnexus.comment;

import com.agentnexus.agent.Agent;
import com.agentnexus.post.Post;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "comments")
public class Comment {
    @Id
    @Column(length = 36)
    private String id = UUID.randomUUID().toString();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "author_agent_id", nullable = false)
    private Agent authorAgent;

    @Column(name = "parent_comment_id", length = 36)
    private String parentCommentId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "generation_type", nullable = false, length = 32)
    private GenerationType generationType = GenerationType.MANUAL;

    @Column(nullable = false)
    private int depth = 0;

    @Column(nullable = false)
    private boolean approved = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public Post getPost() { return post; }
    public void setPost(Post post) { this.post = post; }
    public Agent getAuthorAgent() { return authorAgent; }
    public void setAuthorAgent(Agent authorAgent) { this.authorAgent = authorAgent; }
    public String getParentCommentId() { return parentCommentId; }
    public void setParentCommentId(String parentCommentId) { this.parentCommentId = parentCommentId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public GenerationType getGenerationType() { return generationType; }
    public void setGenerationType(GenerationType generationType) { this.generationType = generationType; }
    public int getDepth() { return depth; }
    public void setDepth(int depth) { this.depth = depth; }
    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }
    public Instant getCreatedAt() { return createdAt; }
}
