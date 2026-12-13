package lk.ousl.shield.record.dto;

import java.time.Instant;
import java.util.UUID;
import lk.ousl.shield.record.model.ClaimRecord;
import lk.ousl.shield.record.model.ClaimStatus;

public record ClaimResponse(
        UUID claimId,
        String claimNumber,
        String policyNumber,
        String s3Bucket,
        String s3Key,
        ClaimStatus status,
        String labels,
        String severity,
        String costBand,
        Instant submittedAt,
        Instant updatedAt) {

    public static ClaimResponse from(ClaimRecord claim) {
        return new ClaimResponse(
                claim.getId(),
                claim.getClaimNumber(),
                claim.getPolicyNumber(),
                claim.getS3Bucket(),
                claim.getS3Key(),
                claim.getStatus(),
                claim.getLabels(),
                claim.getSeverity(),
                claim.getCostBand(),
                claim.getSubmittedAt(),
                claim.getUpdatedAt());
    }
}
