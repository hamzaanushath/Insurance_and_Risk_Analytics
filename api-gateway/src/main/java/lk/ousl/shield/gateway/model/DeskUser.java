package lk.ousl.shield.gateway.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "users")
public class DeskUser {

    @Id
    @Column(length = 32)
    private String userId;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, length = 80)
    private String passwordHash;

    private Instant lastAccessedAt;

    @Column(nullable = false)
    private Instant createdAt;

    protected DeskUser() {
    }

    public DeskUser(String userId, String fullName, String passwordHash, Instant lastAccessedAt, Instant createdAt) {
        this.userId = userId;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.lastAccessedAt = lastAccessedAt;
        this.createdAt = createdAt;
    }

    public String getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Instant getLastAccessedAt() {
        return lastAccessedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setLastAccessedAt(Instant lastAccessedAt) {
        this.lastAccessedAt = lastAccessedAt;
    }
}
