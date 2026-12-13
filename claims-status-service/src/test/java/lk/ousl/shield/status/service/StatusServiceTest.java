package lk.ousl.shield.status.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lk.ousl.shield.status.client.ImageLink;
import lk.ousl.shield.status.client.RecordClient;
import lk.ousl.shield.status.dto.StoredClaim;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StatusServiceTest {

    @Mock
    private RecordClient records;
    @Mock
    private ImageLink images;

    @Test
    void returnsTheCostBandAndAPresignedImageLink() {
        UUID claimId = UUID.randomUUID();
        Instant submittedAt = Instant.parse("2026-12-13T08:15:00Z");
        when(records.get(claimId)).thenReturn(new StoredClaim(
                claimId, "CLM-10001", "SM-10001", "claims/a.jpg", "ESTIMATED", "MODERATE", "LKR 75000-200000", submittedAt));
        when(images.presign("claims/a.jpg")).thenReturn("https://photos.example/claims/a.jpg");

        var response = new StatusService(records, images).get(claimId);

        assertThat(response.status()).isEqualTo("ESTIMATED");
        assertThat(response.costBand()).isEqualTo("LKR 75000-200000");
        assertThat(response.imageUrl()).contains("claims/a.jpg");
        assertThat(response.submittedAt()).isEqualTo(submittedAt);
        assertThat(response.claimNumber()).isEqualTo("CLM-10001");
    }

    @Test
    void listsEveryClaimWithAnImageLink() {
        UUID claimId = UUID.randomUUID();
        Instant submittedAt = Instant.parse("2026-12-13T08:15:00Z");
        when(records.list()).thenReturn(List.of(new StoredClaim(
                claimId, "CLM-10001", "SM-10001", "claims/a.jpg", "QUEUED", null, null, submittedAt)));
        when(images.presign("claims/a.jpg")).thenReturn("https://photos.example/claims/a.jpg");

        var response = new StatusService(records, images).list();

        assertThat(response).hasSize(1);
        assertThat(response.get(0).claimId()).isEqualTo(claimId);
        assertThat(response.get(0).status()).isEqualTo("QUEUED");
        assertThat(response.get(0).imageUrl()).contains("claims/a.jpg");
        assertThat(response.get(0).submittedAt()).isEqualTo(submittedAt);
    }
}
