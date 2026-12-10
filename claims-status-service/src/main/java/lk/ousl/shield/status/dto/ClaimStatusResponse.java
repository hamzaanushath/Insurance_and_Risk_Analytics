package lk.ousl.shield.status.dto;

import java.util.UUID;

public record ClaimStatusResponse(
        UUID claimId,
        String policyNumber,
        String status,
        String severity,
        String costBand,
        String imageUrl) {
}
