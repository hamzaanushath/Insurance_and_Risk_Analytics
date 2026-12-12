package lk.ousl.shield.status.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import lk.ousl.shield.status.dto.ClaimStatusResponse;
import lk.ousl.shield.status.service.StatusService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class StatusControllerTest {

    @Mock
    private StatusService status;

    @Test
    void listsEveryClaim() throws Exception {
        UUID claimId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        when(status.list()).thenReturn(List.of(new ClaimStatusResponse(
                claimId, "SM-10001", "QUEUED", null, null, "https://photos.example/a.jpg")));
        var mockMvc = MockMvcBuilders.standaloneSetup(new StatusController(status)).build();

        mockMvc.perform(get("/api/claims"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].claimId").value(claimId.toString()))
                .andExpect(jsonPath("$[0].status").value("QUEUED"));
    }
}
