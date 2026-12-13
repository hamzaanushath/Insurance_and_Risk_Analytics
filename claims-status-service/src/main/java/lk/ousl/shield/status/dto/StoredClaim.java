package lk.ousl.shield.status.dto;

import java.time.Instant;
import java.util.UUID;

public record StoredClaim(
        UUID claimId,
        String claimNumber,
        String policyNumber,
        String s3Key,
        String status,
        String severity,
        String costBand,
        Instant submittedAt) {
}
