package lk.ousl.shield.intake.client;

import lk.ousl.shield.intake.dto.PolicyView;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class PolicyClient {

    private final RestClient restClient;

    public PolicyClient(RestClient.Builder builder, @Value("${app.policy-url}") String policyUrl) {
        this.restClient = builder.baseUrl(policyUrl).build();
    }

    public PolicyView get(String policyNumber) {
        return restClient.get().uri("/api/policies/{policyNumber}", policyNumber).retrieve().body(PolicyView.class);
    }
}
