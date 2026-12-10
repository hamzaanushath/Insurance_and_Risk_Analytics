package lk.ousl.shield.intake.dto;

import java.util.UUID;

public record ClaimMessage(UUID claimId, String policyNumber, String s3Bucket, String s3Key, String submittedAt) {

    public String toJson() {
        return "{\"claimId\":\"" + claimId + "\",\"policyNumber\":\"" + policyNumber
                + "\",\"s3Bucket\":\"" + s3Bucket + "\",\"s3Key\":\"" + s3Key
                + "\",\"submittedAt\":\"" + submittedAt + "\"}";
    }
}
