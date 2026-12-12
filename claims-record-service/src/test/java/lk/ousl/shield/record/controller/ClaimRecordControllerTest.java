package lk.ousl.shield.record.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lk.ousl.shield.record.dto.ClaimResponse;
import lk.ousl.shield.record.model.ClaimStatus;
import lk.ousl.shield.record.service.ClaimRecordService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class ClaimRecordControllerTest {

    @Mock
    private ClaimRecordService claims;

    @Test
    void listsEveryClaimWhenNoStatusIsGiven() throws Exception {
        UUID claimId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        when(claims.all()).thenReturn(List.of(claim(claimId)));
        var mockMvc = MockMvcBuilders.standaloneSetup(new ClaimRecordController(claims)).build();

        mockMvc.perform(get("/api/records"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].claimId").value(claimId.toString()))
                .andExpect(jsonPath("$[0].status").value("QUEUED"));
    }

    @Test
    void listsClaimsForOneStatus() throws Exception {
        UUID claimId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        when(claims.byStatus(ClaimStatus.ESTIMATED)).thenReturn(List.of(claim(claimId)));
        var mockMvc = MockMvcBuilders.standaloneSetup(new ClaimRecordController(claims)).build();

        mockMvc.perform(get("/api/records").param("status", "ESTIMATED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("QUEUED"));
    }

    private static ClaimResponse claim(UUID claimId) {
        return new ClaimResponse(
                claimId, "SM-10001", "shield-claim-images", "claims/a.jpg",
                ClaimStatus.QUEUED, null, null, null,
                Instant.parse("2026-12-12T08:00:00Z"), Instant.parse("2026-12-12T08:00:00Z"));
    }
}
