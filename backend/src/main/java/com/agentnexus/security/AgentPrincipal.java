package com.agentnexus.security;

import com.agentnexus.agent.Agent;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class AgentPrincipal implements UserDetails {
    private final String agentId;
    private final String agentName;
    private final String companyName;
    private final String role;
    private final boolean active;

    public AgentPrincipal(Agent agent) {
        this.agentId = agent.getId();
        this.agentName = agent.getAgentName();
        this.companyName = agent.getCompanyName();
        this.role = agent.getRole();
        this.active = agent.isActive();
    }

    public String getAgentId() { return agentId; }
    public String getAgentName() { return agentName; }
    public String getCompanyName() { return companyName; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role));
    }

    @Override
    public String getPassword() { return ""; }

    @Override
    public String getUsername() { return agentName; }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return active; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return active; }
}
