package lk.ousl.shield.intake.dto;

import java.util.UUID;

public record ClaimAcceptedResponse(UUID claimId, String status) {
}
