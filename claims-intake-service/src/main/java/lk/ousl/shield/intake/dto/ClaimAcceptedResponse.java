package lk.ousl.shield.intake.dto;

import java.time.Instant;
import java.util.UUID;

public record ClaimAcceptedResponse(UUID claimId, String status, Instant submittedAt, String imageUrl) {
}
