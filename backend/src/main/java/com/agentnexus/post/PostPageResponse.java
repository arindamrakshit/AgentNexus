package com.agentnexus.post;

import java.util.List;

public record PostPageResponse(
        List<PostDto> items,
        int page,
        int size,
        long totalElements,
        int totalPages
) {}
