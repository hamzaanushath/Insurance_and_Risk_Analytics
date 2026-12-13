package lk.ousl.shield.intake.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;
import lk.ousl.shield.intake.exception.GlobalExceptionHandler;
import lk.ousl.shield.intake.exception.PolicyNotCoveredException;
import lk.ousl.shield.intake.model.AcceptedClaim;
import lk.ousl.shield.intake.service.IntakeService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class IntakeControllerTest {

    @Mock
    private IntakeService intake;

    @Test
    void uploadReturnsAccepted() throws Exception {
        UUID claimId = UUID.randomUUID();
        Instant submittedAt = Instant.parse("2026-12-13T08:15:00Z");
        when(intake.submit(eq("SM-10001"), any(), eq("image/jpeg")))
                .thenReturn(new AcceptedClaim(claimId, "CLM-10001", "QUEUED", submittedAt, "https://photos.example/a.jpg"));
        var mockMvc = MockMvcBuilders.standaloneSetup(new IntakeController(intake))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(multipart("/api/claims")
                        .file(new MockMultipartFile("photo", "crash.jpg", "image/jpeg", new byte[] {1, 2}))
                        .param("policyNumber", "SM-10001"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.claimId").value(claimId.toString()))
                .andExpect(jsonPath("$.claimNumber").value("CLM-10001"))
                .andExpect(jsonPath("$.status").value("QUEUED"))
                .andExpect(jsonPath("$.submittedAt").value("2026-12-13T08:15:00Z"))
                .andExpect(jsonPath("$.imageUrl").value("https://photos.example/a.jpg"));
    }

    @Test
    void lapsedPolicyReturnsConflict() throws Exception {
        when(intake.submit(eq("SM-10002"), any(), any())).thenThrow(new PolicyNotCoveredException("SM-10002"));
        var mockMvc = MockMvcBuilders.standaloneSetup(new IntakeController(intake))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(multipart("/api/claims")
                        .file(new MockMultipartFile("photo", "crash.jpg", "image/jpeg", new byte[] {1}))
                        .param("policyNumber", "SM-10002"))
                .andExpect(status().isConflict());
    }
}
