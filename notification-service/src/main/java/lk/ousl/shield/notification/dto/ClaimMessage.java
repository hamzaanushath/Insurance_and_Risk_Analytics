package lk.ousl.shield.notification.dto;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record ClaimMessage(UUID claimId, String policyNumber, String s3Bucket, String s3Key, String submittedAt) {

    public static ClaimMessage parse(String json) {
        return new ClaimMessage(
                UUID.fromString(field(json, "claimId")),
                field(json, "policyNumber"),
                field(json, "s3Bucket"),
                field(json, "s3Key"),
                field(json, "submittedAt"));
    }

    private static String field(String json, String name) {
        Matcher matcher = Pattern.compile("\"" + name + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        if (!matcher.find()) {
            throw new IllegalArgumentException("Missing " + name);
        }
        return matcher.group(1);
    }
}
