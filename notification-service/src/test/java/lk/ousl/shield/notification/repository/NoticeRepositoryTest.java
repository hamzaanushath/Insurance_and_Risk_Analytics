package lk.ousl.shield.notification.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import lk.ousl.shield.notification.model.ClaimNotice;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class NoticeRepositoryTest {

    @Autowired
    private NoticeRepository notices;

    @Test
    void findsANoticeByClaimId() {
        UUID claimId = UUID.randomUUID();
        notices.save(new ClaimNotice(UUID.randomUUID(), claimId, "SNS", "ready", Instant.parse("2026-12-09T08:00:00Z")));

        assertThat(notices.findByClaimId(claimId)).isPresent();
        assertThat(notices.findAllByOrderBySentAtDesc()).extracting(ClaimNotice::getClaimId).contains(claimId);
    }
}
