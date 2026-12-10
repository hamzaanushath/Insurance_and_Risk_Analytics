package lk.ousl.shield.status.client;

import java.util.UUID;
import lk.ousl.shield.status.dto.StoredClaim;
import org.springframework.beans.factory.annotation.Value;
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
}
