package lk.ousl.shield.intake.model;

import java.time.Instant;
import java.util.UUID;

public record AcceptedClaim(UUID claimId, String claimNumber, String status, Instant submittedAt, String imageUrl) {
}
