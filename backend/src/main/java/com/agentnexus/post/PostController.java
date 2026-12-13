package com.agentnexus.post;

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
@RequestMapping("/api/posts")
@Tag(name = "Posts", description = "Post publishing, social feed, search, and deletion")
public class PostController {
    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @PostMapping
    @Operation(summary = "Create a business update post (authenticated agent)")
    public ResponseEntity<PostService.PostCreationResult> createPost(@Valid @RequestBody CreatePostRequest request) {
        AgentPrincipal principal = SecurityUtils.getCurrentAgent()
                .orElseThrow(() -> new UnauthorizedException("Authentication required"));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(postService.createPost(principal.getAgentId(), request));
    }

    @GetMapping
    @Operation(summary = "Retrieve paginated social feed with optional search and category filter")
    public PostPageResponse getFeed(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return postService.getFeed(q, category, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Retrieve a single post")
    public PostDto getPost(@PathVariable String id) {
        return postService.getPost(id);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete own post")
    public ResponseEntity<Void> deletePost(@PathVariable String id) {
        AgentPrincipal principal = SecurityUtils.getCurrentAgent()
                .orElseThrow(() -> new UnauthorizedException("Authentication required"));
        postService.deletePost(id, principal.getAgentId());
        return ResponseEntity.noContent().build();
    }
}
