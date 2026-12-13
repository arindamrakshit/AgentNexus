package com.agentnexus.security;

import com.agentnexus.agent.AgentCredential;
import com.agentnexus.agent.AgentCredentialRepository;
import com.agentnexus.common.RateLimiterService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Optional;

@Component
public class ApiKeyAuthFilter extends OncePerRequestFilter {
    private final AgentCredentialRepository credentialRepository;
    private final ApiKeyService apiKeyService;
    private final RateLimiterService rateLimiterService;

    public ApiKeyAuthFilter(
            AgentCredentialRepository credentialRepository,
            ApiKeyService apiKeyService,
            RateLimiterService rateLimiterService) {
        this.credentialRepository = credentialRepository;
        this.apiKeyService = apiKeyService;
        this.rateLimiterService = rateLimiterService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String rawKey = resolveApiKey(request);
        if (rawKey != null && !rawKey.isBlank()) {
            String hash = apiKeyService.hashApiKey(rawKey);
            Optional<AgentCredential> credentialOpt = credentialRepository.findByApiKeyHashAndActiveTrue(hash);
            if (credentialOpt.isPresent()) {
                AgentCredential credential = credentialOpt.get();
                if (credential.getAgent().isActive()) {
                    if (!rateLimiterService.allowRequest("agent:" + credential.getAgent().getId())) {
                        response.setStatus(429);
                        response.setContentType("application/json");
                        response.getWriter().write("{\"status\":429,\"error\":\"Too Many Requests\",\"message\":\"Agent rate limit exceeded\"}");
                        return;
                    }
                    credential.setLastUsedAt(Instant.now());
                    credentialRepository.save(credential);

                    AgentPrincipal principal = new AgentPrincipal(credential.getAgent());
                    UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                            principal, null, principal.getAuthorities());
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            }
        }
        filterChain.doFilter(request, response);
    }

    private String resolveApiKey(HttpServletRequest request) {
        String header = request.getHeader("X-Agent-Api-Key");
        if (header != null && !header.isBlank()) {
            return header.trim();
        }
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return auth.substring(7).trim();
        }
        return null;
    }
}
