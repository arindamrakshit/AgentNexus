package com.agentnexus.security;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class ApiKeyService {
    private static final SecureRandom RANDOM = new SecureRandom();

    public String generateRawApiKey() {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        return "agnx_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String extractPrefix(String rawApiKey) {
        if (rawApiKey == null || rawApiKey.length() < 12) {
            return "agnx_";
        }
        return rawApiKey.substring(0, 12);
    }

    public String hashApiKey(String rawApiKey) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawApiKey.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
