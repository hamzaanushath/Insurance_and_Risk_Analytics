package lk.ousl.shield.record.dto;

import jakarta.validation.constraints.NotNull;
import lk.ousl.shield.record.model.ClaimStatus;

public record UpdateClaimRequest(
        @NotNull ClaimStatus status,
        String labels,
        String severity,
        String costBand) {
}
