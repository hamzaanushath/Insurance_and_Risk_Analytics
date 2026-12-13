package lk.ousl.shield.gateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class RouteIndexTest {

    private final RouteIndex routes = new RouteIndex();

    @Test
    void uploadGoesToIntakeAndPollGoesToStatus() {
        assertThat(routes.serviceFor("POST", "/api/claims")).isEqualTo("claims-intake-service");
        assertThat(routes.serviceFor("GET", "/api/claims")).isEqualTo("claims-status-service");
        assertThat(routes.serviceFor("GET", "/api/claims/11111111-1111-1111-1111-111111111111"))
                .isEqualTo("claims-status-service");
        assertThat(routes.serviceFor("GET", "/api/policies")).isEqualTo("policy-service");
        assertThat(routes.serviceFor("GET", "/api/policies/SM-10001")).isEqualTo("policy-service");
        assertThat(routes.serviceFor("POST", "/api/policies")).isEqualTo("policy-service");
        assertThat(routes.serviceFor("GET", "/api/notifications")).isEqualTo("notification-service");
        assertThat(routes.serviceFor("GET", "/api/notifications/11111111-1111-1111-1111-111111111111"))
                .isEqualTo("notification-service");
    }

    @Test
    void unknownPathIsRejected() {
        assertThatThrownBy(() -> routes.serviceFor("DELETE", "/api/claims"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
