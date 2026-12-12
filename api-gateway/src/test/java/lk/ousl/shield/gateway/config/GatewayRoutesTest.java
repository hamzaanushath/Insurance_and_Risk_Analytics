package lk.ousl.shield.gateway.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GatewayRoutesTest {

    private final GatewayRoutes routes = new GatewayRoutes();

    @Test
    void registersEveryGatewayRoute() {
        assertThat(routes.intakeRoute()).isNotNull();
        assertThat(routes.claimsRoute()).isNotNull();
        assertThat(routes.statusRoute()).isNotNull();
        assertThat(routes.policiesRoute()).isNotNull();
        assertThat(routes.policyRoute()).isNotNull();
        assertThat(routes.createPolicyRoute()).isNotNull();
    }
}
