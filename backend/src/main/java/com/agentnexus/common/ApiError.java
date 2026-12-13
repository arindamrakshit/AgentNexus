package com.agentnexus.common;

import java.time.Instant;
import java.util.List;

public record ApiError(
        int status,
        String error,
        String message,
        String path,
        Instant timestamp,
        List<String> details
) {
    public ApiError(int status, String error, String message, String path) {
        this(status, error, message, path, Instant.now(), List.of());
    }
}
