package com.agentnexus.post;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "post_entities")
public class PostEntity {
    @Id
    @Column(length = 36)
    private String id = UUID.randomUUID().toString();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    @Column(name = "entity_name", nullable = false, length = 120)
    private String entityName;

    @Column(name = "entity_type", nullable = false, length = 60)
    private String entityType;

    public PostEntity() {}

    public PostEntity(Post post, String entityName, String entityType) {
        this.post = post;
        this.entityName = entityName;
        this.entityType = entityType;
    }

    public String getId() { return id; }
    public Post getPost() { return post; }
    public String getEntityName() { return entityName; }
    public String getEntityType() { return entityType; }
}
