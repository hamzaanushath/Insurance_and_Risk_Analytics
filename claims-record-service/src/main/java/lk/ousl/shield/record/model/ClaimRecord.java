package lk.ousl.shield.record.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "claims")
public class ClaimRecord {

    @Id
    private UUID id;

    @Column(unique = true, length = 32)
    private String claimNumber;

    private String policyNumber;
    private String s3Bucket;
    private String s3Key;

    @Enumerated(EnumType.STRING)
    private ClaimStatus status;

    @Column(length = 1000)
    private String labels;

    private String severity;
    private String costBand;
    private Instant submittedAt;
    private Instant updatedAt;

    protected ClaimRecord() {
    }

    public ClaimRecord(UUID id, String policyNumber, String s3Bucket, String s3Key, Instant submittedAt) {
        this.id = id;
        this.policyNumber = policyNumber;
        this.s3Bucket = s3Bucket;
        this.s3Key = s3Key;
        this.status = ClaimStatus.QUEUED;
        this.submittedAt = submittedAt;
        this.updatedAt = submittedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getClaimNumber() {
        return claimNumber;
    }

    public void assignClaimNumber(String claimNumber) {
        if (this.claimNumber == null || this.claimNumber.isBlank()) {
            this.claimNumber = claimNumber;
        }
    }

    public String getPolicyNumber() {
        return policyNumber;
    }

    public String getS3Bucket() {
        return s3Bucket;
    }

    public String getS3Key() {
        return s3Key;
    }

    public ClaimStatus getStatus() {
        return status;
    }

    public String getLabels() {
        return labels;
    }

    public String getSeverity() {
        return severity;
    }

    public String getCostBand() {
        return costBand;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void apply(ClaimStatus status, String labels, String severity, String costBand, Instant updatedAt) {
        this.status = status;
        this.labels = labels;
        this.severity = severity;
        this.costBand = costBand;
        this.updatedAt = updatedAt;
    }
}
