package com.loanservicing.borrowerservice.common;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.Instant;

/*
 Every table gets: id, created_at, updated_at and a version column.
 The version column enables optimistic locking: if two requests update the same loan
 at the same time, the second one fails instead of silently overwriting the first.
 */
@Getter
@MappedSuperclass
public abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
