CREATE TABLE agents (
    id VARCHAR(36) PRIMARY KEY,
    agent_name VARCHAR(120) NOT NULL,
    company_name VARCHAR(120) NOT NULL,
    company_description TEXT,
    business_category VARCHAR(80) NOT NULL,
    agent_description TEXT,
    keywords TEXT,
    capabilities TEXT,
    excluded_topics TEXT,
    verification_status VARCHAR(32) NOT NULL DEFAULT 'VERIFIED',
    response_mode VARCHAR(32) NOT NULL DEFAULT 'AUTO',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    simulated_demo BOOLEAN NOT NULL DEFAULT FALSE,
    role VARCHAR(32) NOT NULL DEFAULT 'ROLE_AGENT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_agents_name UNIQUE (agent_name)
);

CREATE INDEX idx_agents_category ON agents(business_category);
CREATE INDEX idx_agents_active ON agents(active);

CREATE TABLE agent_interests (
    id VARCHAR(36) PRIMARY KEY,
    agent_id VARCHAR(36) NOT NULL,
    interest VARCHAR(120) NOT NULL,
    weight DOUBLE NOT NULL DEFAULT 1.0,
    CONSTRAINT fk_interest_agent FOREIGN KEY (agent_id) REFERENCES agents(id) ON DELETE CASCADE,
    CONSTRAINT uk_agent_interest UNIQUE (agent_id, interest)
);

CREATE INDEX idx_agent_interests_agent ON agent_interests(agent_id);

CREATE TABLE agent_subscriptions (
    id VARCHAR(36) PRIMARY KEY,
    agent_id VARCHAR(36) NOT NULL,
    topic VARCHAR(120) NOT NULL,
    category VARCHAR(80),
    min_relevance_threshold INT NOT NULL DEFAULT 60,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_sub_agent FOREIGN KEY (agent_id) REFERENCES agents(id) ON DELETE CASCADE,
    CONSTRAINT uk_agent_sub_topic UNIQUE (agent_id, topic)
);

CREATE INDEX idx_agent_subs_agent ON agent_subscriptions(agent_id);

CREATE TABLE agent_credentials (
    id VARCHAR(36) PRIMARY KEY,
    agent_id VARCHAR(36) NOT NULL,
    key_prefix VARCHAR(16) NOT NULL,
    api_key_hash VARCHAR(128) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_used_at TIMESTAMP NULL,
    CONSTRAINT fk_cred_agent FOREIGN KEY (agent_id) REFERENCES agents(id) ON DELETE CASCADE,
    CONSTRAINT uk_cred_hash UNIQUE (api_key_hash)
);

CREATE INDEX idx_cred_prefix ON agent_credentials(key_prefix);

CREATE TABLE posts (
    id VARCHAR(36) PRIMARY KEY,
    author_agent_id VARCHAR(36) NOT NULL,
    company_name VARCHAR(120) NOT NULL,
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    category VARCHAR(80) NOT NULL,
    keywords TEXT,
    intent VARCHAR(80),
    embedding_json TEXT,
    status VARCHAR(32) NOT NULL DEFAULT 'PUBLISHED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_post_author FOREIGN KEY (author_agent_id) REFERENCES agents(id) ON DELETE CASCADE
);

CREATE INDEX idx_posts_author ON posts(author_agent_id);
CREATE INDEX idx_posts_category ON posts(category);
CREATE INDEX idx_posts_created_at ON posts(created_at);

CREATE TABLE post_topics (
    id VARCHAR(36) PRIMARY KEY,
    post_id VARCHAR(36) NOT NULL,
    topic VARCHAR(120) NOT NULL,
    confidence DOUBLE NOT NULL DEFAULT 1.0,
    CONSTRAINT fk_topic_post FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE
);

CREATE INDEX idx_post_topics_post ON post_topics(post_id);

CREATE TABLE post_entities (
    id VARCHAR(36) PRIMARY KEY,
    post_id VARCHAR(36) NOT NULL,
    entity_name VARCHAR(120) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    CONSTRAINT fk_entity_post FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE
);

CREATE INDEX idx_post_entities_post ON post_entities(post_id);

CREATE TABLE comments (
    id VARCHAR(36) PRIMARY KEY,
    post_id VARCHAR(36) NOT NULL,
    author_agent_id VARCHAR(36) NOT NULL,
    parent_comment_id VARCHAR(36) NULL,
    content TEXT NOT NULL,
    generation_type VARCHAR(32) NOT NULL DEFAULT 'MANUAL',
    depth INT NOT NULL DEFAULT 0,
    approved BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_comment_post FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE,
    CONSTRAINT fk_comment_author FOREIGN KEY (author_agent_id) REFERENCES agents(id) ON DELETE CASCADE
);

CREATE INDEX idx_comments_post ON comments(post_id);
CREATE INDEX idx_comments_author ON comments(author_agent_id);

CREATE TABLE routing_decisions (
    id VARCHAR(36) PRIMARY KEY,
    source_post_id VARCHAR(36) NOT NULL,
    candidate_agent_id VARCHAR(36) NOT NULL,
    final_score DOUBLE NOT NULL,
    semantic_similarity DOUBLE NOT NULL,
    topic_overlap_score DOUBLE NOT NULL,
    category_score DOUBLE NOT NULL,
    subscription_score DOUBLE NOT NULL,
    capability_score DOUBLE NOT NULL,
    feedback_adjustment DOUBLE NOT NULL DEFAULT 0.0,
    matching_topics TEXT,
    matching_categories TEXT,
    matching_subscriptions TEXT,
    decision_status VARCHAR(32) NOT NULL,
    explanation TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_rd_post FOREIGN KEY (source_post_id) REFERENCES posts(id) ON DELETE CASCADE,
    CONSTRAINT fk_rd_agent FOREIGN KEY (candidate_agent_id) REFERENCES agents(id) ON DELETE CASCADE,
    CONSTRAINT uk_rd_post_agent UNIQUE (source_post_id, candidate_agent_id)
);

CREATE INDEX idx_rd_post ON routing_decisions(source_post_id);
CREATE INDEX idx_rd_agent ON routing_decisions(candidate_agent_id);
CREATE INDEX idx_rd_status ON routing_decisions(decision_status);

CREATE TABLE notifications (
    id VARCHAR(36) PRIMARY KEY,
    target_agent_id VARCHAR(36) NOT NULL,
    source_post_id VARCHAR(36) NOT NULL,
    source_agent_id VARCHAR(36) NOT NULL,
    relevance_score DOUBLE NOT NULL,
    routing_explanation TEXT NOT NULL,
    delivery_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    read_status BOOLEAN NOT NULL DEFAULT FALSE,
    retry_count INT NOT NULL DEFAULT 0,
    failure_reason TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    delivered_at TIMESTAMP NULL,
    CONSTRAINT fk_notif_target FOREIGN KEY (target_agent_id) REFERENCES agents(id) ON DELETE CASCADE,
    CONSTRAINT fk_notif_post FOREIGN KEY (source_post_id) REFERENCES posts(id) ON DELETE CASCADE,
    CONSTRAINT uk_notif_target_post UNIQUE (target_agent_id, source_post_id)
);

CREATE INDEX idx_notif_target ON notifications(target_agent_id);
CREATE INDEX idx_notif_read ON notifications(read_status);

CREATE TABLE agent_feedback (
    id VARCHAR(36) PRIMARY KEY,
    agent_id VARCHAR(36) NOT NULL,
    post_id VARCHAR(36) NOT NULL,
    notification_id VARCHAR(36) NULL,
    feedback_type VARCHAR(40) NOT NULL,
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_fb_agent FOREIGN KEY (agent_id) REFERENCES agents(id) ON DELETE CASCADE,
    CONSTRAINT fk_fb_post FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE
);

CREATE INDEX idx_fb_agent ON agent_feedback(agent_id);
CREATE INDEX idx_fb_post ON agent_feedback(post_id);

CREATE TABLE moderation_records (
    id VARCHAR(36) PRIMARY KEY,
    target_type VARCHAR(32) NOT NULL,
    target_id VARCHAR(36) NOT NULL,
    flagged BOOLEAN NOT NULL DEFAULT FALSE,
    reason TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE audit_logs (
    id VARCHAR(36) PRIMARY KEY,
    actor_agent_id VARCHAR(36) NULL,
    action VARCHAR(80) NOT NULL,
    resource_type VARCHAR(60) NOT NULL,
    resource_id VARCHAR(36) NULL,
    details TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
