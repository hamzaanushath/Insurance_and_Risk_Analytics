package lk.ousl.shield.gateway.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import lk.ousl.shield.gateway.client.ServiceDirectory;
import lk.ousl.shield.gateway.exception.GlobalExceptionHandler;
import lk.ousl.shield.gateway.service.RouteIndex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class GatewayControllerTest {

    @Mock
    private ServiceDirectory directory;

    @Test
    void listsThePublicRoutes() throws Exception {
        var mockMvc = MockMvcBuilders.standaloneSetup(new GatewayController(new RouteIndex(), directory)).build();

        mockMvc.perform(get("/api/gateway/routes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1]").value("GET /api/claims -> claims-status-service"))
                .andExpect(jsonPath("$[4]").value("GET /api/policies -> policy-service"))
                .andExpect(jsonPath("$[7]").value("GET /api/notifications/{claimId} -> notification-service"));
    }

    @Test
    void listsDiscoveredInstances() throws Exception {
        when(directory.instances("claims-intake-service")).thenReturn(List.of("http://10.0.0.8:8081"));
        var mockMvc = MockMvcBuilders.standaloneSetup(new GatewayController(new RouteIndex(), directory)).build();

        mockMvc.perform(get("/api/gateway/services/claims-intake-service"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("http://10.0.0.8:8081"));
    }

    @Test
    void unknownServiceReturnsNotFound() throws Exception {
        when(directory.instances("missing")).thenThrow(new IllegalArgumentException("No route for GET /missing"));
        var mockMvc = MockMvcBuilders.standaloneSetup(new GatewayController(new RouteIndex(), directory))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(get("/api/gateway/services/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No route for GET /missing"));
    }
}
