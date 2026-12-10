package lk.ousl.shield.record.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public record CreateClaimRequest(
        @NotNull UUID claimId,
        @NotBlank String policyNumber,
        @NotBlank String s3Bucket,
        @NotBlank String s3Key,
        @NotNull Instant submittedAt) {
}
