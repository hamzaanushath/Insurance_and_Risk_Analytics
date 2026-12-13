package lk.ousl.shield.gateway.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class DeskSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void policiesRequireATokenAndLoginIssuesOne() throws Exception {
        mockMvc.perform(get("/api/policies"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Sign in required"));

        var login = mockMvc.perform(signed(post("/api/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"Thasneem\",\"password\":\"password\"}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("Thasneem"))
                .andReturn();

        JsonNode body = json.readTree(login.getResponse().getContentAsString());
        String token = body.get("token").asText();
        mockMvc.perform(get("/").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/gateway/routes"))
                .andExpect(status().isOk());
        assertThatThrownBy(() -> mockMvc.perform(get("/api/policies").header("Authorization", "Bearer " + token)))
                .hasMessageContaining("503");
    }

    @Test
    void theSixDeskRoutesRejectAnAnonymousCaller() throws Exception {
        mockMvc.perform(post("/api/policies").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(signed(post("/api/policies").contentType(MediaType.APPLICATION_JSON).content("{}")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/policies/SM-10001")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/claims")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/claims")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/claims/claim-1")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/policies").header("Authorization", "Bearer not-a-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Sign in required"));
    }

    @Test
    void aBearerTokenReachesTheServiceWithoutTheSignInCookie() throws Exception {
        var login = mockMvc.perform(signed(post("/api/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"Anushath\",\"password\":\"password\"}")))
                .andExpect(status().isOk())
                .andReturn();
        String token = json.readTree(login.getResponse().getContentAsString()).get("token").asText();
        assertThatThrownBy(() -> mockMvc.perform(post("/api/policies")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"policyNumber\":\"SM-10006\",\"holderName\":\"Mohamed Anushath\","
                                + "\"vehicleRegistration\":\"BLB 4233\",\"status\":\"ACTIVE\","
                                + "\"coverLimit\":250000,\"deductible\":12000}")))
                .hasMessageContaining("503");
    }

    @Test
    void aSignedInSaveReachesTheService() throws Exception {
        var login = mockMvc.perform(signed(post("/api/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"Anushath\",\"password\":\"password\"}")))
                .andExpect(status().isOk())
                .andReturn();
        String token = json.readTree(login.getResponse().getContentAsString()).get("token").asText();
        assertThatThrownBy(() -> mockMvc.perform(signed(post("/api/policies")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"policyNumber\":\"SM-10006\",\"holderName\":\"Mohamed Anushath\","
                                + "\"vehicleRegistration\":\"BLB 4233\",\"status\":\"ACTIVE\","
                                + "\"coverLimit\":250000,\"deductible\":12000}"))))
                .hasMessageContaining("503");
    }

    @Test
    void theDeskPageAndAFailedSignInStayOnTheGateway() throws Exception {
        mockMvc.perform(get("/desk.css")).andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith("text/css"));
        mockMvc.perform(get("/desk.js")).andExpect(status().isOk());
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(signed(post("/api/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"Thasneem\",\"password\":\"nope\"}")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("User ID or password is not recognised"));
    }

    private MockHttpServletRequestBuilder signed(MockHttpServletRequestBuilder request) throws Exception {
        var issued = mockMvc.perform(get("/api/csrf")).andExpect(status().isOk()).andReturn();
        JsonNode body = json.readTree(issued.getResponse().getContentAsString());
        Cookie cookie = issued.getResponse().getCookie("XSRF-TOKEN");
        assertThat(cookie).isNotNull();
        return request.cookie(cookie).header(body.get("headerName").asText(), body.get("token").asText());
    }
}
