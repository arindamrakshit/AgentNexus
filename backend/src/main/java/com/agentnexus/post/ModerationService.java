package com.agentnexus.post;

import com.agentnexus.common.BadRequestException;
import com.agentnexus.common.PromptInjectionGuard;
import org.springframework.stereotype.Service;

@Service
public class ModerationService {
    private final PromptInjectionGuard promptInjectionGuard;
    private final ModerationRecordRepository moderationRecordRepository;
    private final PostRepository postRepository;

    public ModerationService(
            PromptInjectionGuard promptInjectionGuard,
            ModerationRecordRepository moderationRecordRepository,
            PostRepository postRepository) {
        this.promptInjectionGuard = promptInjectionGuard;
        this.moderationRecordRepository = moderationRecordRepository;
        this.postRepository = postRepository;
    }

    public void validateNewPost(String authorAgentId, String title, String content) {
        if (promptInjectionGuard.containsInjectionAttempt(title) || promptInjectionGuard.containsInjectionAttempt(content)) {
            moderationRecordRepository.save(new ModerationRecord("POST", authorAgentId, true, "Prompt injection pattern detected"));
            throw new BadRequestException("Post rejected by security moderation: unsafe instruction pattern detected");
        }
        if (postRepository.existsByAuthorAgentIdAndTitleIgnoreCaseAndStatus(authorAgentId, title.trim(), PostStatus.PUBLISHED)) {
            moderationRecordRepository.save(new ModerationRecord("POST", authorAgentId, true, "Duplicate post title"));
            throw new BadRequestException("Duplicate post detected with the same title for this agent");
        }
    }
}
