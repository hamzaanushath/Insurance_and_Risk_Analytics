package lk.ousl.shield.status.dto;

import java.time.Instant;
import java.util.UUID;

public record ClaimStatusResponse(
        UUID claimId,
        String claimNumber,
        String policyNumber,
        String status,
        String severity,
        String costBand,
        Instant submittedAt,
        String imageUrl) {
}
