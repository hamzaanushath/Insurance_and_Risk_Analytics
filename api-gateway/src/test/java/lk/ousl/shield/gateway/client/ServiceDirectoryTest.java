package lk.ousl.shield.gateway.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;

@ExtendWith(MockitoExtension.class)
class ServiceDirectoryTest {

    @Mock
    private DiscoveryClient discoveryClient;

    @Mock
    private ServiceInstance first;

    @Mock
    private ServiceInstance second;

    @Test
    void listsRegisteredInstanceUris() {
        when(first.getUri()).thenReturn(URI.create("http://10.0.0.8:8081"));
        when(second.getUri()).thenReturn(URI.create("http://10.0.0.9:8081"));
        when(discoveryClient.getInstances("claims-intake-service")).thenReturn(List.of(first, second));

        assertThat(new ServiceDirectory(discoveryClient).instances("claims-intake-service"))
                .containsExactly("http://10.0.0.8:8081", "http://10.0.0.9:8081");
    }
}
