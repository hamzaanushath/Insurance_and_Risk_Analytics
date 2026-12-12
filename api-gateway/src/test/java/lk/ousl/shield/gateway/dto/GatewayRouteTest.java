package lk.ousl.shield.gateway.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GatewayRouteTest {

    @Test
    void keepsTheMethodPathAndService() {
        var route = new GatewayRoute("GET", "/api/claims", "claims-status-service");

        assertThat(route.method()).isEqualTo("GET");
        assertThat(route.path()).isEqualTo("/api/claims");
        assertThat(route.serviceId()).isEqualTo("claims-status-service");
    }
}
