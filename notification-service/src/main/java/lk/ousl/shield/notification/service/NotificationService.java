package lk.ousl.shield.notification.service;

import java.time.Instant;
import java.util.UUID;
import lk.ousl.shield.notification.client.NoticePublisher;
import lk.ousl.shield.notification.client.RecordClient;
import lk.ousl.shield.notification.dto.ClaimMessage;
import lk.ousl.shield.notification.model.ClaimNotice;
import lk.ousl.shield.notification.repository.NoticeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NoticeRepository notices;
    private final NoticePublisher publisher;
    private final RecordClient records;

    public NotificationService(NoticeRepository notices, NoticePublisher publisher, RecordClient records) {
        this.notices = notices;
        this.publisher = publisher;
        this.records = records;
    }

    @Transactional
    public boolean notify(ClaimMessage message) {
        if (notices.findByClaimId(message.claimId()).isPresent()) {
            return false;
        }
        String text = "Claim " + message.claimId() + " for policy " + message.policyNumber() + " has an estimate.";
        publisher.publish(text);
        notices.save(new ClaimNotice(UUID.randomUUID(), message.claimId(), "SNS", text, Instant.now()));
        records.markNotified(message.claimId());
        return true;
    }
}
