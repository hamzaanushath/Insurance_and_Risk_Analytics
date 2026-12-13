package lk.ousl.shield.record.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import lk.ousl.shield.record.exception.ClaimNotFoundException;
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
        existing.assignClaimNumber("CLM-10001");
        when(claims.findById(claimId)).thenReturn(Optional.of(existing));

        var response = new ClaimRecordService(claims).create(new CreateClaimRequest(
                claimId, "SM-10001", "shield-claim-images", existing.getS3Key(), existing.getSubmittedAt()));

        assertThat(response.status()).isEqualTo(ClaimStatus.QUEUED);
        assertThat(response.claimNumber()).isEqualTo("CLM-10001");
        verify(claims, never()).save(any());
    }

    @Test
    void createPersistsANewClaim() {
        UUID claimId = UUID.randomUUID();
        Instant submitted = Instant.parse("2026-12-09T08:00:00Z");
        when(claims.findById(claimId)).thenReturn(Optional.empty());
        when(claims.save(any(ClaimRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = new ClaimRecordService(claims).create(new CreateClaimRequest(
                claimId, "SM-10001", "shield-claim-images", "claims/a.jpg", submitted));

        assertThat(response.claimId()).isEqualTo(claimId);
        assertThat(response.claimNumber()).isEqualTo("CLM-10001");
        assertThat(response.policyNumber()).isEqualTo("SM-10001");
        assertThat(response.s3Key()).isEqualTo("claims/a.jpg");
        assertThat(response.status()).isEqualTo(ClaimStatus.QUEUED);
        assertThat(response.submittedAt()).isEqualTo(submitted);
        verify(claims).save(any(ClaimRecord.class));
    }

    @Test
    void nextClaimNumberFollowsTheHighestSuffix() {
        UUID claimId = UUID.randomUUID();
        when(claims.findById(claimId)).thenReturn(Optional.empty());
        when(claims.claimNumbers()).thenReturn(java.util.Arrays.asList("CLM-10004", "NOTE", "CLM-", "CLM-ABC", null));
        when(claims.save(any(ClaimRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = new ClaimRecordService(claims).create(new CreateClaimRequest(
                claimId, "SM-10001", "shield-claim-images", "claims/a.jpg", Instant.parse("2026-12-09T08:00:00Z")));

        assertThat(response.claimNumber()).isEqualTo("CLM-10005");
    }

    @Test
    void listsEveryClaim() {
        UUID claimId = UUID.randomUUID();
        ClaimRecord existing = new ClaimRecord(claimId, "SM-10001", "shield-claim-images", "claims/a.jpg", Instant.parse("2026-12-09T08:00:00Z"));
        when(claims.findAllByOrderBySubmittedAtDescIdDesc()).thenReturn(List.of(existing));

        var response = new ClaimRecordService(claims).all();

        assertThat(response).hasSize(1);
        assertThat(response.get(0).claimId()).isEqualTo(claimId);
        assertThat(response.get(0).claimNumber()).isEqualTo("CLM-10001");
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

    @Test
    void notifiedClaimDoesNotMoveBackwards() {
        UUID claimId = UUID.randomUUID();
        ClaimRecord existing = queued(claimId);
        existing.apply(ClaimStatus.NOTIFIED, "bumper,dent", "MODERATE", "LKR 75000-200000", Instant.parse("2026-12-09T08:01:00Z"));
        when(claims.findById(claimId)).thenReturn(Optional.of(existing));

        var response = new ClaimRecordService(claims).update(claimId, new UpdateClaimRequest(
                ClaimStatus.ESTIMATED, "scratch", "MINOR", "LKR 1"));

        assertThat(response.status()).isEqualTo(ClaimStatus.NOTIFIED);
        assertThat(response.labels()).isEqualTo("bumper,dent");
        assertThat(response.severity()).isEqualTo("MODERATE");
        assertThat(response.costBand()).isEqualTo("LKR 75000-200000");
    }

    @Test
    void getReturnsTheStoredClaim() {
        UUID claimId = UUID.randomUUID();
        when(claims.findById(claimId)).thenReturn(Optional.of(queued(claimId)));

        var response = new ClaimRecordService(claims).get(claimId);

        assertThat(response.claimId()).isEqualTo(claimId);
        assertThat(response.status()).isEqualTo(ClaimStatus.QUEUED);
        assertThat(response.policyNumber()).isEqualTo("SM-10001");
    }

    @Test
    void getRejectsAnUnknownClaim() {
        UUID claimId = UUID.randomUUID();
        when(claims.findById(claimId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new ClaimRecordService(claims).get(claimId))
                .isInstanceOf(ClaimNotFoundException.class)
                .hasMessage("Claim not found: " + claimId);
    }

    @Test
    void updateRejectsAnUnknownClaim() {
        UUID claimId = UUID.randomUUID();
        when(claims.findById(claimId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new ClaimRecordService(claims).update(
                claimId, new UpdateClaimRequest(ClaimStatus.ESTIMATED, "bumper", "MODERATE", "LKR 75000-200000")))
                .isInstanceOf(ClaimNotFoundException.class)
                .hasMessage("Claim not found: " + claimId);
    }

    @Test
    void byStatusReturnsMatchingClaims() {
        UUID claimId = UUID.randomUUID();
        ClaimRecord existing = queued(claimId);
        existing.apply(ClaimStatus.ESTIMATED, "bumper,dent", "MODERATE", "LKR 75000-200000", Instant.parse("2026-12-09T08:02:00Z"));
        when(claims.findByStatus(ClaimStatus.ESTIMATED)).thenReturn(List.of(existing));

        var response = new ClaimRecordService(claims).byStatus(ClaimStatus.ESTIMATED);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).claimId()).isEqualTo(claimId);
        assertThat(response.get(0).status()).isEqualTo(ClaimStatus.ESTIMATED);
        assertThat(response.get(0).costBand()).isEqualTo("LKR 75000-200000");
    }

    private static ClaimRecord queued(UUID claimId) {
        return new ClaimRecord(claimId, "SM-10001", "shield-claim-images", "claims/a.jpg", Instant.parse("2026-12-09T08:00:00Z"));
    }
}
