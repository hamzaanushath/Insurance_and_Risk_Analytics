package lk.ousl.shield.status.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class ClaimSnapshotTest {

    @Test
    void keepsTheClaimStatusAndImage() {
        UUID claimId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        var snapshot = new ClaimSnapshot(claimId, "QUEUED", "https://photos.example/a.jpg");

        assertThat(snapshot.claimId()).isEqualTo(claimId);
        assertThat(snapshot.status()).isEqualTo("QUEUED");
        assertThat(snapshot.imageUrl()).isEqualTo("https://photos.example/a.jpg");
    }
}
