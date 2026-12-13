package lk.ousl.shield.notification.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lk.ousl.shield.notification.model.ClaimNotice;
import lk.ousl.shield.notification.repository.NoticeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class NoticeControllerTest {

    @Mock
    private NoticeRepository notices;

    @Test
    void listsNotices() throws Exception {
        UUID claimId = UUID.fromString("11111111-2222-3333-4444-555555555555");
        when(notices.findAllByOrderBySentAtDesc()).thenReturn(List.of(
                new ClaimNotice(UUID.randomUUID(), claimId, "SNS", "estimate ready", Instant.parse("2026-12-13T08:00:00Z"))));
        var mockMvc = MockMvcBuilders.standaloneSetup(new NoticeController(notices)).build();

        mockMvc.perform(get("/api/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].claimId").value(claimId.toString()))
                .andExpect(jsonPath("$[0].message").value("estimate ready"));
    }
}
