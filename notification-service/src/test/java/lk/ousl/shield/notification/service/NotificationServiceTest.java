package lk.ousl.shield.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lk.ousl.shield.notification.client.NoticePublisher;
import lk.ousl.shield.notification.client.RecordClient;
import lk.ousl.shield.notification.dto.ClaimMessage;
import lk.ousl.shield.notification.model.ClaimNotice;
import lk.ousl.shield.notification.repository.NoticeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NoticeRepository notices;
    @Mock
    private NoticePublisher publisher;
    @Mock
    private RecordClient records;

    @Test
    void publishesOnceAndMarksTheClaimNotified() {
        UUID claimId = UUID.randomUUID();
        when(notices.findByClaimId(claimId)).thenReturn(Optional.empty());
        ClaimMessage message = new ClaimMessage(claimId, "SM-10001", "shield-claim-images", "claims/a.jpg", "2026-12-09T08:00:00Z");

        boolean sent = new NotificationService(notices, publisher, records).notify(message);

        assertThat(sent).isTrue();
        verify(publisher).publish(org.mockito.ArgumentMatchers.contains(claimId.toString()));
        verify(records).markNotified(claimId);
        verify(notices).save(any());
    }

    @Test
    void aRepeatedEstimateDoesNotSendASecondNotice() {
        UUID claimId = UUID.randomUUID();
        when(notices.findByClaimId(claimId)).thenReturn(Optional.of(
                new ClaimNotice(UUID.randomUUID(), claimId, "SNS", "sent", Instant.now())));

        boolean sent = new NotificationService(notices, publisher, records)
                .notify(new ClaimMessage(claimId, "SM-10001", "b", "k", "2026-12-09T08:00:00Z"));

        assertThat(sent).isFalse();
        verify(publisher, never()).publish(any());
    }
}
