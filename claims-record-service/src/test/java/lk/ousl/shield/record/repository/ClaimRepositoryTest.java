package lk.ousl.shield.record.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import lk.ousl.shield.record.model.ClaimRecord;
import lk.ousl.shield.record.model.ClaimStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class ClaimRepositoryTest {

    @Autowired
    private ClaimRepository claims;

    @Test
    void findsQueuedClaims() {
        claims.save(new ClaimRecord(UUID.randomUUID(), "SM-10001", "shield-claim-images", "claims/a.jpg", Instant.parse("2026-12-09T08:00:00Z")));

        assertThat(claims.findByStatus(ClaimStatus.QUEUED)).hasSize(1);
    }
}
