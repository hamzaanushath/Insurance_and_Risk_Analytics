package lk.ousl.shield.intake.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import lk.ousl.shield.intake.client.ClaimQueue;
import lk.ousl.shield.intake.client.ObjectStorage;
import lk.ousl.shield.intake.client.PhotoLink;
import lk.ousl.shield.intake.client.PolicyClient;
import lk.ousl.shield.intake.client.RecordClient;
import lk.ousl.shield.intake.config.AwsSettings;
import lk.ousl.shield.intake.dto.PolicyView;
import lk.ousl.shield.intake.exception.PolicyNotCoveredException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class IntakeServiceTest {

    @Mock
    private PolicyClient policies;
    @Mock
    private ObjectStorage storage;
    @Mock
    private RecordClient records;
    @Mock
    private ClaimQueue queue;
    @Mock
    private PhotoLink photos;

    private final AwsSettings aws = new AwsSettings("us-east-1", "", "", "", "shield-claim-images", "shield-claims-intake", "");

    @Test
    void activePolicyStoresThePhotoThenTheRowThenTheQueueMessage() {
        when(policies.get("SM-10001")).thenReturn(new PolicyView("SM-10001", "A. Perera", "WP-CAB-1001", "ACTIVE"));
        when(photos.link(any())).thenReturn("https://photos.example/claims/a.jpg");
        when(records.create(any(), any(), any(), any(), any())).thenReturn("CLM-10001");

        var accepted = new IntakeService(policies, storage, records, queue, aws, photos)
                .submit("SM-10001", new byte[] {1, 2, 3}, "image/jpeg");

        assertThat(accepted.status()).isEqualTo("QUEUED");
        assertThat(accepted.claimNumber()).isEqualTo("CLM-10001");
        assertThat(accepted.submittedAt()).isNotNull();
        assertThat(accepted.imageUrl()).isEqualTo("https://photos.example/claims/a.jpg");
        verify(storage).store(org.mockito.ArgumentMatchers.contains(accepted.claimId().toString()), any(), any());
        verify(records).create(org.mockito.ArgumentMatchers.eq(accepted.claimId()), org.mockito.ArgumentMatchers.eq("SM-10001"), any(), any(), any());
        verify(queue).send(any());
    }

    @Test
    void lapsedPolicyIsRejectedBeforeAnyWrite() {
        when(policies.get("SM-10002")).thenReturn(new PolicyView("SM-10002", "N. Silva", "WP-CAB-1002", "LAPSED"));

        assertThatThrownBy(() -> new IntakeService(policies, storage, records, queue, aws, photos)
                .submit("SM-10002", new byte[] {1}, "image/jpeg"))
                .isInstanceOf(PolicyNotCoveredException.class);
        verify(storage, never()).store(any(), any(), any());
        verify(queue, never()).send(any());
    }
}
