package com.pa_ya.middleware.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * JPA entity representing a user stored in PostgreSQL.
 *
 * <p>Passwords are stored as BCrypt hashes. Roles are stored as a
 * comma-separated string (e.g., {@code ROLE_USER,ROLE_ADMIN}).</p>
 */
@Entity
@Table(name = "users")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserEntity {

    /** Primary key, auto-incremented. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Unique username used as JWT subject. */
    @Column(nullable = false, unique = true, length = 100)
    private String username;

    /** BCrypt-hashed password. Never logged or serialized. */
    @Column(nullable = false, length = 255)
    private String password;

    /**
     * Comma-separated list of roles.
     * Example: {@code ROLE_USER,ROLE_ADMIN}
     */
    @Column(nullable = false, length = 255)
    private String roles;

    /** Whether the user account is active. */
    @Column(nullable = false)
    private boolean enabled;

    /** Record creation timestamp. */
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    /** Record last-update timestamp. */
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /** Sets timestamps before persisting. */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /** Updates the updated_at timestamp before every update. */
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
