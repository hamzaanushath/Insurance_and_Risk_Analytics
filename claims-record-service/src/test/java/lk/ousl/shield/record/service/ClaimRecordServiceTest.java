package lk.ousl.shield.record.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lk.ousl.shield.record.dto.CreateClaimRequest;
import lk.ousl.shield.record.dto.UpdateClaimRequest;
import lk.ousl.shield.record.model.ClaimRecord;
import lk.ousl.shield.record.model.ClaimStatus;
import lk.ousl.shield.record.repository.ClaimRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ClaimRecordServiceTest {

    @Mock
    private ClaimRepository claims;

    @Test
    void createIsIdempotentForTheSameClaimId() {
        UUID claimId = UUID.randomUUID();
        ClaimRecord existing = new ClaimRecord(claimId, "SM-10001", "shield-claim-images", "claims/2026/12/" + claimId + ".jpg", Instant.parse("2026-12-09T08:00:00Z"));
        when(claims.findById(claimId)).thenReturn(Optional.of(existing));

        var response = new ClaimRecordService(claims).create(new CreateClaimRequest(
                claimId, "SM-10001", "shield-claim-images", existing.getS3Key(), existing.getSubmittedAt()));

        assertThat(response.status()).isEqualTo(ClaimStatus.QUEUED);
        verify(claims, never()).save(any());
    }

    @Test
    void listsEveryClaim() {
        UUID claimId = UUID.randomUUID();
        ClaimRecord existing = new ClaimRecord(claimId, "SM-10001", "shield-claim-images", "claims/a.jpg", Instant.parse("2026-12-09T08:00:00Z"));
        when(claims.findAll()).thenReturn(List.of(existing));

        var response = new ClaimRecordService(claims).all();

        assertThat(response).hasSize(1);
        assertThat(response.get(0).claimId()).isEqualTo(claimId);
        assertThat(response.get(0).status()).isEqualTo(ClaimStatus.QUEUED);
    }

    @Test
    void updateMovesQueuedClaimToEstimated() {
        UUID claimId = UUID.randomUUID();
        ClaimRecord existing = new ClaimRecord(claimId, "SM-10001", "shield-claim-images", "claims/2026/12/" + claimId + ".jpg", Instant.parse("2026-12-09T08:00:00Z"));
        when(claims.findById(claimId)).thenReturn(Optional.of(existing));

        var response = new ClaimRecordService(claims).update(claimId, new UpdateClaimRequest(
                ClaimStatus.ESTIMATED, "bumper,dent", "MODERATE", "LKR 75000-200000"));

        assertThat(response.status()).isEqualTo(ClaimStatus.ESTIMATED);
        assertThat(response.costBand()).isEqualTo("LKR 75000-200000");
    }

    @Test
    void markingNotifiedKeepsTheEstimate() {
        UUID claimId = UUID.randomUUID();
        ClaimRecord existing = new ClaimRecord(claimId, "SM-10001", "shield-claim-images", "claims/a.jpg", Instant.parse("2026-12-09T08:00:00Z"));
        existing.apply(ClaimStatus.ESTIMATED, "bumper,dent", "MODERATE", "LKR 75000-200000", Instant.parse("2026-12-09T08:01:00Z"));
        when(claims.findById(claimId)).thenReturn(Optional.of(existing));

        var response = new ClaimRecordService(claims).update(claimId, new UpdateClaimRequest(ClaimStatus.NOTIFIED, null, null, null));

        assertThat(response.status()).isEqualTo(ClaimStatus.NOTIFIED);
        assertThat(response.severity()).isEqualTo("MODERATE");
        assertThat(response.costBand()).isEqualTo("LKR 75000-200000");
    }
}
