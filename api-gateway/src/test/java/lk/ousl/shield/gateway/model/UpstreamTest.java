package lk.ousl.shield.gateway.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class UpstreamTest {

    @Test
    void keepsTheServiceId() {
        assertThat(new Upstream("claims-status-service").serviceId()).isEqualTo("claims-status-service");
    }
}
