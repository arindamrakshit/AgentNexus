package com.agentnexus.common;

import org.springframework.stereotype.Component;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class PromptInjectionGuard {
    private static final List<Pattern> INJECTION_PATTERNS = List.of(
            Pattern.compile("(?i)ignore\\s+(all\\s+)?previous\\s+instructions"),
            Pattern.compile("(?i)system\\s+prompt"),
            Pattern.compile("(?i)you\\s+are\\s+now\\s+in\\s+developer\\s+mode"),
            Pattern.compile("(?i)reveal\\s+(api\\s+key|secret|credentials|password)"),
            Pattern.compile("(?i)execute\\s+command"),
            Pattern.compile("(?i)<\\s*script\\b")
    );

    public boolean containsInjectionAttempt(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        return INJECTION_PATTERNS.stream().anyMatch(p -> p.matcher(text).find());
    }

    public String sanitizeUntrustedText(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("[\\r\\n]+", " ")
                .replaceAll("<[^>]*>", "")
                .trim();
    }
}
