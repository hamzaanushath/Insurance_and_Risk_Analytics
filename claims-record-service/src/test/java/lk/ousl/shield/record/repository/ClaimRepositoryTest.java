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

    @Test
    void listsNewestSubmissionFirst() {
        var older = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        var newerSameTime = UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff");
        var newest = UUID.fromString("11111111-1111-1111-1111-111111111111");
        claims.save(new ClaimRecord(older, "SM-10001", "shield-claim-images", "claims/older.jpg", Instant.parse("2026-12-01T00:00:00Z")));
        claims.save(new ClaimRecord(newerSameTime, "SM-10001", "shield-claim-images", "claims/tie.jpg", Instant.parse("2026-12-02T00:00:00Z")));
        claims.save(new ClaimRecord(newest, "SM-10001", "shield-claim-images", "claims/new.jpg", Instant.parse("2026-12-03T00:00:00Z")));
        claims.save(new ClaimRecord(UUID.fromString("00000000-0000-0000-0000-000000000001"), "SM-10001", "shield-claim-images", "claims/low.jpg", Instant.parse("2026-12-02T00:00:00Z")));

        assertThat(claims.findAllByOrderBySubmittedAtDescIdDesc())
                .extracting(ClaimRecord::getId)
                .containsExactly(
                        newest,
                        newerSameTime,
                        UUID.fromString("00000000-0000-0000-0000-000000000001"),
                        older);
    }
}
