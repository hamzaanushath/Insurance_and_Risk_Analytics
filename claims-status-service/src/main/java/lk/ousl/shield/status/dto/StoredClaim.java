package lk.ousl.shield.status.dto;

import java.util.UUID;

public record StoredClaim(
        UUID claimId,
        String policyNumber,
        String s3Key,
        String status,
        String severity,
        String costBand) {
}
