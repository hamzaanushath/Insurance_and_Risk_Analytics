package lk.ousl.shield.assessment.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import lk.ousl.shield.assessment.client.DamageVision;
import lk.ousl.shield.assessment.client.EstimatePublisher;
import lk.ousl.shield.assessment.client.ImageStore;
import lk.ousl.shield.assessment.client.RecordClient;
import lk.ousl.shield.assessment.dto.ClaimMessage;
import lk.ousl.shield.assessment.dto.StoredClaim;
import lk.ousl.shield.assessment.model.DamageEstimate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AssessmentServiceTest {

    @Mock
    private RecordClient records;
    @Mock
    private ImageStore images;
    @Mock
    private DamageVision vision;
    @Mock
    private EstimatePublisher estimates;

    @Test
    void writesTheEstimateThenPublishes() {
        UUID claimId = UUID.randomUUID();
        var message = new ClaimMessage(claimId, "SM-10001", "shield-claim-images", "claims/a.jpg", "2026-12-09T08:00:00Z");
        var estimate = new DamageEstimate(List.of("Bumper"), "MODERATE", "LKR 75000-200000");
        when(records.get(claimId)).thenReturn(new StoredClaim(claimId, "QUEUED"));
        when(images.read("claims/a.jpg")).thenReturn(new byte[] {1});
        when(vision.inspect(new byte[] {1})).thenReturn(estimate);

        new AssessmentService(records, images, vision, estimates).assess(message);

        verify(records).update(claimId, "ASSESSING", null);
        verify(records).update(claimId, "ESTIMATED", estimate);
        verify(estimates).publish(message);
    }

    @Test
    void anAlreadyEstimatedClaimIsNotProcessedAgain() {
        UUID claimId = UUID.randomUUID();
        when(records.get(claimId)).thenReturn(new StoredClaim(claimId, "ESTIMATED"));
        var message = new ClaimMessage(claimId, "SM-10001", "b", "k", "2026-12-09T08:00:00Z");

        new AssessmentService(records, images, vision, estimates).assess(message);

        verify(vision, never()).inspect(org.mockito.ArgumentMatchers.any());
        verify(estimates, never()).publish(message);
    }

    @Test
    void aMissingClaimIsNotAssessed() {
        UUID claimId = UUID.randomUUID();
        when(records.get(claimId)).thenReturn(null);
        var message = new ClaimMessage(claimId, "SM-10001", "b", "k", "2026-12-09T08:00:00Z");

        assertThatThrownBy(() -> new AssessmentService(records, images, vision, estimates).assess(message))
                .isInstanceOf(IllegalStateException.class);

        verify(vision, never()).inspect(org.mockito.ArgumentMatchers.any());
        verify(estimates, never()).publish(message);
    }
}
