package lk.ousl.shield.discovery.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RegistryServiceTest {

    @Test
    void nameIsDiscoveryServer() {
        assertThat(new RegistryService().name()).isEqualTo("discovery-server");
    }
}
