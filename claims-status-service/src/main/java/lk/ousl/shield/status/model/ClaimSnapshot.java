package lk.ousl.shield.status.model;

import java.util.UUID;

public record ClaimSnapshot(UUID claimId, String status, String imageUrl) {
}
