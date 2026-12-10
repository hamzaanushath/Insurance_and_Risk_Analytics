package lk.ousl.shield.discovery.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class DiscoveryControllerTest {

    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new DiscoveryController()).build();

    @Test
    void registryInfoIsPublic() throws Exception {
        mockMvc.perform(get("/api/registry"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("discovery-server"));
    }
}
