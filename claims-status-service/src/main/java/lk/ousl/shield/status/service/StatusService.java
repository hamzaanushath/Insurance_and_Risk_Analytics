package lk.ousl.shield.status.service;

import java.util.List;
import java.util.UUID;
import lk.ousl.shield.status.client.ImageLink;
import lk.ousl.shield.status.client.RecordClient;
import lk.ousl.shield.status.dto.ClaimStatusResponse;
import lk.ousl.shield.status.dto.StoredClaim;
import org.springframework.stereotype.Service;

@Service
public class StatusService {

    private final RecordClient records;
    private final ImageLink images;

    public StatusService(RecordClient records, ImageLink images) {
        this.records = records;
        this.images = images;
    }

    public List<ClaimStatusResponse> list() {
        return records.list().stream().map(this::toResponse).toList();
    }

    public ClaimStatusResponse get(UUID claimId) {
        return toResponse(records.get(claimId));
    }

    private ClaimStatusResponse toResponse(StoredClaim claim) {
        return new ClaimStatusResponse(
                claim.claimId(),
                claim.claimNumber(),
                claim.policyNumber(),
                claim.status(),
                claim.severity(),
                claim.costBand(),
                claim.submittedAt(),
                images.presign(claim.s3Key()));
    }
}
