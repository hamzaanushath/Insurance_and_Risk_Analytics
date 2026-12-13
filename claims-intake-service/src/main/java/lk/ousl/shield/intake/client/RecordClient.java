package lk.ousl.shield.intake.client;

import java.time.Instant;
import java.util.UUID;
import lk.ousl.shield.intake.dto.QueuedClaim;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class RecordClient {

    private final RestClient restClient;

    public RecordClient(RestClient.Builder builder, @Value("${app.record-url}") String recordUrl) {
        this.restClient = builder.baseUrl(recordUrl).build();
    }

    public String create(UUID claimId, String policyNumber, String bucket, String key, Instant submittedAt) {
        SavedClaim saved = restClient.post()
                .uri("/api/records")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new NewClaim(claimId, policyNumber, bucket, key, submittedAt))
                .retrieve()
                .body(SavedClaim.class);
        return saved == null ? "" : saved.claimNumber();
    }

    public java.util.List<QueuedClaim> queued() {
        return restClient.get()
                .uri("/api/records?status=QUEUED")
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
    }

    public record NewClaim(UUID claimId, String policyNumber, String s3Bucket, String s3Key, Instant submittedAt) {
    }

    public record SavedClaim(UUID claimId, String claimNumber) {
    }
}
