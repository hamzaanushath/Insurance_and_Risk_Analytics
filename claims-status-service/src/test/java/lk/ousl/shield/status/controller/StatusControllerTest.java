package lk.ousl.shield.status.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lk.ousl.shield.status.dto.ClaimStatusResponse;
import lk.ousl.shield.status.exception.ClaimNotFoundException;
import lk.ousl.shield.status.exception.GlobalExceptionHandler;
import lk.ousl.shield.status.service.StatusService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.format.support.DefaultFormattingConversionService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.HttpClientErrorException;

@ExtendWith(MockitoExtension.class)
class StatusControllerTest {

    @Mock
    private StatusService status;

    @Test
    void listsEveryClaim() throws Exception {
        UUID claimId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        Instant submittedAt = Instant.parse("2026-12-13T08:15:00Z");
        when(status.list()).thenReturn(List.of(new ClaimStatusResponse(
                claimId, "CLM-10001", "SM-10001", "QUEUED", null, null, submittedAt, "https://photos.example/a.jpg")));
        var mockMvc = mockMvc();

        mockMvc.perform(get("/api/claims"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].claimId").value(claimId.toString()))
                .andExpect(jsonPath("$[0].claimNumber").value("CLM-10001"))
                .andExpect(jsonPath("$[0].status").value("QUEUED"))
                .andExpect(jsonPath("$[0].submittedAt").value("2026-12-13T08:15:00Z"));
    }

    @Test
    void returnsOneClaim() throws Exception {
        UUID claimId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        when(status.get(claimId)).thenReturn(new ClaimStatusResponse(
                claimId, "CLM-10002", "SM-10001", "ESTIMATED", "MODERATE", "LKR 75000-200000",
                Instant.parse("2026-12-13T08:15:00Z"), "https://photos.example/a.jpg"));

        mockMvc().perform(get("/api/claims/{claimId}", claimId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.claimId").value(claimId.toString()))
                .andExpect(jsonPath("$.status").value("ESTIMATED"))
                .andExpect(jsonPath("$.costBand").value("LKR 75000-200000"))
                .andExpect(jsonPath("$.imageUrl").value("https://photos.example/a.jpg"));
    }

    @Test
    void unknownClaimReturnsNotFound() throws Exception {
        UUID claimId = UUID.fromString("33333333-3333-3333-3333-333333333333");
        when(status.get(claimId)).thenThrow(new ClaimNotFoundException(claimId));

        mockMvc().perform(get("/api/claims/{claimId}", claimId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Claim not found: " + claimId));
    }

    @Test
    void missingUpstreamClaimReturnsNotFound() throws Exception {
        UUID claimId = UUID.fromString("44444444-4444-4444-4444-444444444444");
        when(status.get(claimId)).thenThrow((HttpClientErrorException.NotFound) HttpClientErrorException.create(
                HttpStatus.NOT_FOUND, "Not Found", HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8));

        mockMvc().perform(get("/api/claims/{claimId}", claimId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Claim not found"));
    }

    private MockMvc mockMvc() {
        var conversion = new DefaultFormattingConversionService();
        conversion.addConverter(String.class, UUID.class, UUID::fromString);
        return MockMvcBuilders.standaloneSetup(new StatusController(status))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setConversionService(conversion)
                .build();
    }
}
