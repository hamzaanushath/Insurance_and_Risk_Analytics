package lk.ousl.shield.intake.service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import lk.ousl.shield.intake.client.ClaimQueue;
import lk.ousl.shield.intake.client.ObjectStorage;
import lk.ousl.shield.intake.client.PhotoLink;
import lk.ousl.shield.intake.client.PolicyClient;
import lk.ousl.shield.intake.client.RecordClient;
import lk.ousl.shield.intake.config.AwsSettings;
import lk.ousl.shield.intake.dto.ClaimMessage;
import lk.ousl.shield.intake.exception.EmptyPhotoException;
import lk.ousl.shield.intake.exception.PolicyNotCoveredException;
import lk.ousl.shield.intake.model.AcceptedClaim;
import org.springframework.stereotype.Service;

@Service
public class IntakeService {

    private final PolicyClient policies;
    private final ObjectStorage storage;
    private final RecordClient records;
    private final ClaimQueue queue;
    private final AwsSettings aws;
    private final PhotoLink photos;

    public IntakeService(PolicyClient policies, ObjectStorage storage, RecordClient records, ClaimQueue queue, AwsSettings aws, PhotoLink photos) {
        this.policies = policies;
        this.storage = storage;
        this.records = records;
        this.queue = queue;
        this.aws = aws;
        this.photos = photos;
    }

    public AcceptedClaim submit(String policyNumber, byte[] photo, String contentType) {
        if (photo == null || photo.length == 0) {
            throw new EmptyPhotoException();
        }
        var policy = policies.get(policyNumber);
        if (!"ACTIVE".equals(policy.status())) {
            throw new PolicyNotCoveredException(policyNumber);
        }
        UUID claimId = UUID.randomUUID();
        Instant submittedAt = Instant.now();
        var date = submittedAt.atZone(ZoneOffset.UTC);
        String key = "claims/" + date.getYear() + "/" + date.getMonthValue() + "/" + claimId + ".jpg";
        storage.store(key, photo, contentType == null ? "image/jpeg" : contentType);
        String claimNumber = records.create(claimId, policyNumber, aws.bucket(), key, submittedAt);
        queue.send(new ClaimMessage(claimId, policyNumber, aws.bucket(), key, submittedAt.toString()));
        return new AcceptedClaim(claimId, claimNumber, "QUEUED", submittedAt, photos.link(key));
    }
}
