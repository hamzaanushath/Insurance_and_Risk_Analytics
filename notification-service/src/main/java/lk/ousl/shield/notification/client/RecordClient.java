package lk.ousl.shield.notification.client;

import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class RecordClient {

    private final RestClient restClient;
    private final String recordUrl;

    public RecordClient(RestClient.Builder builder, @Value("${app.record-url}") String recordUrl) {
        this.restClient = builder.build();
        this.recordUrl = recordUrl;
    }

    public void markNotified(UUID claimId) {
        restClient.put()
                .uri(recordUrl + "/api/records/" + claimId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("status", "NOTIFIED"))
                .retrieve()
                .toBodilessEntity();
    }
}
