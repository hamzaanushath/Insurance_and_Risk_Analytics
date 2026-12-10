package lk.ousl.shield.intake.service;

import lk.ousl.shield.intake.client.ClaimQueue;
import lk.ousl.shield.intake.client.RecordClient;
import lk.ousl.shield.intake.dto.ClaimMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class QueuedClaimSweeper {

    private static final Logger log = LoggerFactory.getLogger(QueuedClaimSweeper.class);

    private final RecordClient records;
    private final ClaimQueue queue;

    public QueuedClaimSweeper(RecordClient records, ClaimQueue queue) {
        this.records = records;
        this.queue = queue;
    }

    @Scheduled(fixedDelay = 60000)
    public void republish() {
        try {
            for (var claim : records.queued()) {
                queue.send(new ClaimMessage(
                        claim.claimId(), claim.policyNumber(), claim.s3Bucket(), claim.s3Key(), claim.submittedAt()));
            }
        } catch (RuntimeException ex) {
            log.warn("Queued claim sweep skipped: {}", ex.getMessage());
        }
    }
}
