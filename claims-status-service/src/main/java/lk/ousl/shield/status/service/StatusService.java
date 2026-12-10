package lk.ousl.shield.status.service;

import java.util.UUID;
import lk.ousl.shield.status.client.ImageLink;
import lk.ousl.shield.status.client.RecordClient;
import lk.ousl.shield.status.dto.ClaimStatusResponse;
import org.springframework.stereotype.Service;

@Service
public class StatusService {

    private final RecordClient records;
    private final ImageLink images;

    public StatusService(RecordClient records, ImageLink images) {
        this.records = records;
        this.images = images;
    }

    public ClaimStatusResponse get(UUID claimId) {
        var claim = records.get(claimId);
        return new ClaimStatusResponse(
                claim.claimId(),
                claim.policyNumber(),
                claim.status(),
                claim.severity(),
                claim.costBand(),
                images.presign(claim.s3Key()));
    }
}
