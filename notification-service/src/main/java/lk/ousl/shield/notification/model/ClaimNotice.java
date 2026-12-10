package lk.ousl.shield.notification.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notifications")
public class ClaimNotice {

    @Id
    private UUID id;

    @Column(unique = true)
    private UUID claimId;

    private String channel;

    @Column(length = 1000)
    private String message;

    private Instant sentAt;

    protected ClaimNotice() {
    }

    public ClaimNotice(UUID id, UUID claimId, String channel, String message, Instant sentAt) {
        this.id = id;
        this.claimId = claimId;
        this.channel = channel;
        this.message = message;
        this.sentAt = sentAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getClaimId() {
        return claimId;
    }

    public String getChannel() {
        return channel;
    }

    public String getMessage() {
        return message;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}
