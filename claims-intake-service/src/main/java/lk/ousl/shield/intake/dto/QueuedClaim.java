package lk.ousl.shield.intake.dto;

import java.util.UUID;

public record QueuedClaim(UUID claimId, String policyNumber, String s3Bucket, String s3Key, String status, String submittedAt) {
}
