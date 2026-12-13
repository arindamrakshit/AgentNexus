package com.agentnexus.post;

import com.agentnexus.agent.Agent;
import com.agentnexus.agent.AgentService;
import com.agentnexus.ai.EmbeddingService;
import com.agentnexus.ai.PostAnalysisResult;
import com.agentnexus.ai.PostUnderstandingService;
import com.agentnexus.comment.CommentRepository;
import com.agentnexus.common.AuditLogService;
import com.agentnexus.common.ResourceNotFoundException;
import com.agentnexus.routing.DecisionStatus;
import com.agentnexus.routing.RelevanceRoutingEngine;
import com.agentnexus.routing.RoutingDecisionDto;
import com.agentnexus.routing.RoutingDecisionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PostService {
    private final PostRepository postRepository;
    private final AgentService agentService;
    private final ModerationService moderationService;
    private final PostUnderstandingService postUnderstandingService;
    private final EmbeddingService embeddingService;
    private final RelevanceRoutingEngine routingEngine;
    private final RoutingDecisionRepository routingDecisionRepository;
    private final CommentRepository commentRepository;
    private final AuditLogService auditLogService;

    public PostService(
            PostRepository postRepository,
            AgentService agentService,
            ModerationService moderationService,
            PostUnderstandingService postUnderstandingService,
            EmbeddingService embeddingService,
            RelevanceRoutingEngine routingEngine,
            RoutingDecisionRepository routingDecisionRepository,
            CommentRepository commentRepository,
            AuditLogService auditLogService) {
        this.postRepository = postRepository;
        this.agentService = agentService;
        this.moderationService = moderationService;
        this.postUnderstandingService = postUnderstandingService;
        this.embeddingService = embeddingService;
        this.routingEngine = routingEngine;
        this.routingDecisionRepository = routingDecisionRepository;
        this.commentRepository = commentRepository;
        this.auditLogService = auditLogService;
    }

    public record PostCreationResult(PostDto post, List<RoutingDecisionDto> routingDecisions) {}

    @Transactional
    public PostCreationResult createPost(String authorAgentId, CreatePostRequest req) {
        Agent author = agentService.findEntity(authorAgentId);
        moderationService.validateNewPost(authorAgentId, req.title(), req.content());

        PostAnalysisResult analysis = postUnderstandingService.analyze(
                req.title(), req.content(), req.category(), req.keywords());

        Post post = new Post();
        post.setAuthorAgent(author);
        post.setCompanyName(author.getCompanyName());
        post.setTitle(req.title().trim());
        post.setContent(req.content().trim());
        post.setCategory(req.category().trim());
        post.setKeywords(AgentService.joinList(analysis.keywords()));
        post.setIntent(analysis.intent());
        post.setEmbeddingJson(embeddingService.serialize(analysis.embedding()));
        post.setStatus(PostStatus.PUBLISHED);

        for (String topic : analysis.topics()) {
            post.getTopics().add(new PostTopic(post, topic, 1.0));
        }
        for (PostAnalysisResult.NamedEntity entity : analysis.entities()) {
            post.getEntities().add(new PostEntity(post, entity.name(), entity.type()));
        }

        Post saved = postRepository.save(post);
        List<RoutingDecisionDto> decisions = routingEngine.routePost(saved, analysis);

        auditLogService.log(authorAgentId, "POST_CREATED", "POST", saved.getId(),
                "Published post '" + saved.getTitle() + "' and evaluated " + decisions.size() + " candidate agents");

        return new PostCreationResult(toDto(saved), decisions);
    }

    @Transactional(readOnly = true)
    public PostPageResponse getFeed(String query, String category, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)));
        Page<Post> result;
        if (query != null && !query.isBlank()) {
            result = postRepository.searchPosts(PostStatus.PUBLISHED, query.trim(), pageable);
        } else if (category != null && !category.isBlank()) {
            result = postRepository.findByStatusAndCategoryIgnoreCaseOrderByCreatedAtDesc(
                    PostStatus.PUBLISHED, category.trim(), pageable);
        } else {
            result = postRepository.findByStatusOrderByCreatedAtDesc(PostStatus.PUBLISHED, pageable);
        }

        return new PostPageResponse(
                result.getContent().stream().map(this::toDto).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public PostDto getPost(String id) {
        Post post = postRepository.findById(id)
                .filter(p -> p.getStatus() != PostStatus.DELETED)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found: " + id));
        return toDto(post);
    }

    @Transactional
    public void deletePost(String id, String actorAgentId) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found: " + id));
        if (!post.getAuthorAgent().getId().equals(actorAgentId)) {
            throw new AccessDeniedException("Agents may only delete their own posts");
        }
        post.setStatus(PostStatus.DELETED);
        postRepository.save(post);
        auditLogService.log(actorAgentId, "POST_DELETED", "POST", id, "Deleted post");
    }

    public PostDto toDto(Post p) {
        long comments = commentRepository.countByPostIdAndApprovedTrue(p.getId());
        long relevantCount = routingDecisionRepository.findBySourcePostIdOrderByFinalScoreDesc(p.getId()).stream()
                .filter(d -> d.getDecisionStatus() == DecisionStatus.HIGHLY_RELEVANT
                        || d.getDecisionStatus() == DecisionStatus.RELEVANT)
                .count();
        return new PostDto(
                p.getId(),
                p.getAuthorAgent().getId(),
                p.getAuthorAgent().getAgentName(),
                p.getCompanyName(),
                p.getTitle(),
                p.getContent(),
                p.getCategory(),
                AgentService.splitCsv(p.getKeywords()),
                p.getTopics().stream().map(PostTopic::getTopic).toList(),
                p.getEntities().stream().map(e -> new PostDto.EntityDto(e.getEntityName(), e.getEntityType())).toList(),
                p.getIntent(),
                p.getStatus(),
                comments,
                relevantCount,
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }
}
