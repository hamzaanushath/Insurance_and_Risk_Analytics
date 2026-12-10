package lk.ousl.shield.assessment.client;

import java.util.UUID;
import lk.ousl.shield.assessment.dto.StoredClaim;
import lk.ousl.shield.assessment.model.DamageEstimate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class RecordClient {

    private final RestClient restClient;

    public RecordClient(RestClient.Builder builder, @Value("${app.record-url}") String recordUrl) {
        this.restClient = builder.baseUrl(recordUrl).build();
    }

    public StoredClaim get(UUID claimId) {
        return restClient.get().uri("/api/records/{claimId}", claimId).retrieve().body(StoredClaim.class);
    }

    public void update(UUID claimId, String status, DamageEstimate estimate) {
        restClient.put()
                .uri("/api/records/{claimId}", claimId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new UpdateClaim(status, estimate == null ? null : estimate.labelText(),
                        estimate == null ? null : estimate.severity(),
                        estimate == null ? null : estimate.costBand()))
                .retrieve()
                .toBodilessEntity();
    }

    public record UpdateClaim(String status, String labels, String severity, String costBand) {
    }
}
