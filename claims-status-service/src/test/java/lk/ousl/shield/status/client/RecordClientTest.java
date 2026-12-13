package lk.ousl.shield.status.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RecordClientTest {

    @Test
    void listsEveryStoredClaim() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://records/api/records"))
                .andRespond(withSuccess("""
                        [{"claimId":"11111111-1111-1111-1111-111111111111","claimNumber":"CLM-10001","policyNumber":"SM-10001",
                          "s3Key":"claims/a.jpg","status":"QUEUED","severity":null,"costBand":null,
                          "submittedAt":"2026-12-13T08:15:00Z"}]
                        """, MediaType.APPLICATION_JSON));

        var claims = new RecordClient(builder, "http://records").list();

        assertThat(claims).hasSize(1);
        assertThat(claims.get(0).policyNumber()).isEqualTo("SM-10001");
        assertThat(claims.get(0).claimNumber()).isEqualTo("CLM-10001");
        assertThat(claims.get(0).submittedAt()).isEqualTo(java.time.Instant.parse("2026-12-13T08:15:00Z"));
        server.verify();
    }

    @Test
    void emptyBodyIsAnEmptyList() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://records/api/records"))
                .andRespond(withSuccess("", MediaType.APPLICATION_JSON));

        assertThat(new RecordClient(builder, "http://records").list()).isEmpty();
    }

    @Test
    void loadsOneStoredClaim() {
        UUID claimId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://records/api/records/" + claimId))
                .andRespond(withSuccess("""
                        {"claimId":"11111111-1111-1111-1111-111111111111","policyNumber":"SM-10001",
                         "s3Key":"claims/a.jpg","status":"ESTIMATED","severity":"MODERATE",
                         "costBand":"LKR 75000-200000"}
                        """, MediaType.APPLICATION_JSON));

        var claim = new RecordClient(builder, "http://records").get(claimId);

        assertThat(claim.claimId()).isEqualTo(claimId);
        assertThat(claim.policyNumber()).isEqualTo("SM-10001");
        assertThat(claim.status()).isEqualTo("ESTIMATED");
        assertThat(claim.costBand()).isEqualTo("LKR 75000-200000");
        server.verify();
    }
}
