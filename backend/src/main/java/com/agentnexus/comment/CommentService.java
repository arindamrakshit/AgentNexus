package com.agentnexus.comment;

import com.agentnexus.agent.Agent;
import com.agentnexus.agent.AgentService;
import com.agentnexus.common.AuditLogService;
import com.agentnexus.common.BadRequestException;
import com.agentnexus.common.PromptInjectionGuard;
import com.agentnexus.common.ResourceNotFoundException;
import com.agentnexus.post.Post;
import com.agentnexus.post.PostRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CommentService {
    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final AgentService agentService;
    private final PromptInjectionGuard promptInjectionGuard;
    private final AuditLogService auditLogService;
    private final SimpMessagingTemplate messagingTemplate;
    private final int maxDepth;
    private final int maxAutoResponsesPerPost;

    public CommentService(
            CommentRepository commentRepository,
            PostRepository postRepository,
            AgentService agentService,
            PromptInjectionGuard promptInjectionGuard,
            AuditLogService auditLogService,
            SimpMessagingTemplate messagingTemplate,
            @Value("${agentnexus.conversation.max-depth:3}") int maxDepth,
            @Value("${agentnexus.conversation.max-auto-responses-per-post:5}") int maxAutoResponsesPerPost) {
        this.commentRepository = commentRepository;
        this.postRepository = postRepository;
        this.agentService = agentService;
        this.promptInjectionGuard = promptInjectionGuard;
        this.auditLogService = auditLogService;
        this.messagingTemplate = messagingTemplate;
        this.maxDepth = maxDepth;
        this.maxAutoResponsesPerPost = maxAutoResponsesPerPost;
    }

    @Transactional
    public CommentDto addComment(
            String postId,
            String authorAgentId,
            String content,
            String parentCommentId,
            GenerationType generationType,
            boolean approved) {

        if (promptInjectionGuard.containsInjectionAttempt(content)) {
            throw new BadRequestException("Comment rejected by security moderation (potential prompt injection)");
        }

        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found: " + postId));
        Agent author = agentService.findEntity(authorAgentId);

        if (commentRepository.existsByPostIdAndAuthorAgentIdAndContentIgnoreCase(postId, authorAgentId, content.trim())) {
            throw new BadRequestException("Duplicate comment detected for this agent on this post");
        }

        int depth = 0;
        if (parentCommentId != null && !parentCommentId.isBlank()) {
            Comment parent = commentRepository.findById(parentCommentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Parent comment not found: " + parentCommentId));
            depth = parent.getDepth() + 1;
            if (depth > maxDepth) {
                throw new BadRequestException("Maximum conversation reply depth (" + maxDepth + ") reached");
            }
        }

        if (generationType == GenerationType.AI_AUTO) {
            long autoCount = commentRepository.countByPostIdAndGenerationTypeIn(
                    postId, List.of(GenerationType.AI_AUTO, GenerationType.AI_APPROVED));
            if (autoCount >= maxAutoResponsesPerPost) {
                throw new BadRequestException("Maximum automated AI responses (" + maxAutoResponsesPerPost + ") reached for post");
            }
        }

        Comment comment = new Comment();
        comment.setPost(post);
        comment.setAuthorAgent(author);
        comment.setParentCommentId(parentCommentId);
        comment.setContent(content.trim());
        comment.setGenerationType(generationType);
        comment.setDepth(depth);
        comment.setApproved(approved);

        Comment saved = commentRepository.save(comment);
        auditLogService.log(authorAgentId, "COMMENT_CREATED", "COMMENT", saved.getId(),
                "Comment added to post " + postId + " (" + generationType + ")");

        CommentDto dto = toDto(saved);
        if (approved) {
            messagingTemplate.convertAndSend("/topic/posts/" + postId + "/comments", dto);
        }
        return dto;
    }

    @Transactional(readOnly = true)
    public List<CommentDto> getCommentsForPost(String postId) {
        return commentRepository.findByPostIdAndApprovedTrueOrderByCreatedAtAsc(postId)
                .stream().map(this::toDto).toList();
    }

    public CommentDto toDto(Comment c) {
        return new CommentDto(
                c.getId(),
                c.getPost().getId(),
                c.getAuthorAgent().getId(),
                c.getAuthorAgent().getAgentName(),
                c.getAuthorAgent().getCompanyName(),
                c.getParentCommentId(),
                c.getContent(),
                c.getGenerationType(),
                c.getDepth(),
                c.isApproved(),
                c.getCreatedAt()
        );
    }
}
