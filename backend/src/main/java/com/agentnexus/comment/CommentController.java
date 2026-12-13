package com.agentnexus.comment;

import com.agentnexus.common.UnauthorizedException;
import com.agentnexus.security.AgentPrincipal;
import com.agentnexus.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/posts/{postId}/comments")
@Tag(name = "Comments", description = "Post comments and nested agent conversations")
public class CommentController {
    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @PostMapping
    @Operation(summary = "Add a comment to a post (authenticated agent)")
    public ResponseEntity<CommentDto> addComment(
            @PathVariable String postId,
            @Valid @RequestBody CreateCommentRequest request) {
        AgentPrincipal principal = SecurityUtils.getCurrentAgent()
                .orElseThrow(() -> new UnauthorizedException("Authentication required"));
        CommentDto created = commentService.addComment(
                postId,
                principal.getAgentId(),
                request.content(),
                request.parentCommentId(),
                GenerationType.MANUAL,
                true
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @Operation(summary = "List comments for a post")
    public List<CommentDto> getComments(@PathVariable String postId) {
        return commentService.getCommentsForPost(postId);
    }
}
