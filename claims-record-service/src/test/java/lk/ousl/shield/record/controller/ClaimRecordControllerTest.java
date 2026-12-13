package lk.ousl.shield.record.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lk.ousl.shield.record.dto.ClaimResponse;
import lk.ousl.shield.record.exception.ClaimNotFoundException;
import lk.ousl.shield.record.exception.GlobalExceptionHandler;
import lk.ousl.shield.record.model.ClaimStatus;
import lk.ousl.shield.record.service.ClaimRecordService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.format.support.DefaultFormattingConversionService;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@ExtendWith(MockitoExtension.class)
class ClaimRecordControllerTest {

    @Mock
    private ClaimRecordService claims;

    @Test
    void listsEveryClaimWhenNoStatusIsGiven() throws Exception {
        UUID claimId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        when(claims.all()).thenReturn(List.of(claim(claimId)));
        var mockMvc = mockMvc();

        mockMvc.perform(get("/api/records"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].claimId").value(claimId.toString()))
                .andExpect(jsonPath("$[0].status").value("QUEUED"));
    }

    @Test
    void listsClaimsForOneStatus() throws Exception {
        UUID claimId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        when(claims.byStatus(ClaimStatus.ESTIMATED)).thenReturn(List.of(claim(claimId)));
        var mockMvc = mockMvc();

        mockMvc.perform(get("/api/records").param("status", "ESTIMATED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("QUEUED"));
    }

    @Test
    void createReturnsTheStoredClaim() throws Exception {
        UUID claimId = UUID.fromString("33333333-3333-3333-3333-333333333333");
        when(claims.create(any())).thenReturn(claim(claimId));

        mockMvc().perform(post("/api/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"claimId":"33333333-3333-3333-3333-333333333333","policyNumber":"SM-10001",
                                 "s3Bucket":"shield-claim-images","s3Key":"claims/a.jpg",
                                 "submittedAt":"2026-12-12T08:00:00Z"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.claimId").value(claimId.toString()))
                .andExpect(jsonPath("$.status").value("QUEUED"));
    }

    @Test
    void incompleteCreateIsRejected() throws Exception {
        mockMvc().perform(post("/api/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Claim request is incomplete"));
    }

    @Test
    void updateReturnsTheRevisedClaim() throws Exception {
        UUID claimId = UUID.fromString("44444444-4444-4444-4444-444444444444");
        when(claims.update(eq(claimId), any())).thenReturn(claim(claimId));

        mockMvc().perform(put("/api/records/{claimId}", claimId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"ESTIMATED","labels":"bumper,dent","severity":"MODERATE",
                                 "costBand":"LKR 75000-200000"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.claimId").value(claimId.toString()))
                .andExpect(jsonPath("$.policyNumber").value("SM-10001"));
    }

    @Test
    void getReturnsOneClaim() throws Exception {
        UUID claimId = UUID.fromString("55555555-5555-5555-5555-555555555555");
        when(claims.get(claimId)).thenReturn(claim(claimId));

        mockMvc().perform(get("/api/records/{claimId}", claimId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.claimId").value(claimId.toString()))
                .andExpect(jsonPath("$.s3Key").value("claims/a.jpg"));
    }

    @Test
    void unknownClaimReturnsNotFound() throws Exception {
        UUID claimId = UUID.fromString("66666666-6666-6666-6666-666666666666");
        when(claims.get(claimId)).thenThrow(new ClaimNotFoundException(claimId));

        mockMvc().perform(get("/api/records/{claimId}", claimId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Claim not found: " + claimId));
    }

    private MockMvc mockMvc() {
        var validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        var conversion = new DefaultFormattingConversionService();
        conversion.addConverter(String.class, UUID.class, UUID::fromString);
        return MockMvcBuilders.standaloneSetup(new ClaimRecordController(claims))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .setConversionService(conversion)
                .build();
    }

    private static ClaimResponse claim(UUID claimId) {
        return new ClaimResponse(
                claimId, "CLM-10001", "SM-10001", "shield-claim-images", "claims/a.jpg",
                ClaimStatus.QUEUED, null, null, null,
                Instant.parse("2026-12-12T08:00:00Z"), Instant.parse("2026-12-12T08:00:00Z"));
    }
}
