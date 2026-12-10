package lk.ousl.shield.assessment.service;

import lk.ousl.shield.assessment.client.DamageVision;
import lk.ousl.shield.assessment.client.EstimatePublisher;
import lk.ousl.shield.assessment.client.ImageStore;
import lk.ousl.shield.assessment.client.RecordClient;
import lk.ousl.shield.assessment.dto.ClaimMessage;
import lk.ousl.shield.assessment.dto.StoredClaim;
import org.springframework.stereotype.Service;

@Service
public class AssessmentService {

    private final RecordClient records;
    private final ImageStore images;
    private final DamageVision vision;
    private final EstimatePublisher estimates;

    public AssessmentService(RecordClient records, ImageStore images, DamageVision vision, EstimatePublisher estimates) {
        this.records = records;
        this.images = images;
        this.vision = vision;
        this.estimates = estimates;
    }

    public void assess(ClaimMessage message) {
        StoredClaim claim = records.get(message.claimId());
        if (claim == null) {
            throw new IllegalStateException("Claim was not found: " + message.claimId());
        }
        String status = claim.status();
        if ("ESTIMATED".equals(status) || "NOTIFIED".equals(status)) {
            return;
        }
        records.update(message.claimId(), "ASSESSING", null);
        var estimate = vision.inspect(images.read(message.s3Key()));
        records.update(message.claimId(), "ESTIMATED", estimate);
        estimates.publish(message);
    }
}
