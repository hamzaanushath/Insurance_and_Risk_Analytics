package lk.ousl.shield.notification.controller;

import java.util.List;
import java.util.UUID;
import lk.ousl.shield.notification.dto.NoticeResponse;
import lk.ousl.shield.notification.exception.NoticeNotFoundException;
import lk.ousl.shield.notification.repository.NoticeRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NoticeController {

    private final NoticeRepository notices;

    public NoticeController(NoticeRepository notices) {
        this.notices = notices;
    }

    @GetMapping
    public List<NoticeResponse> list() {
        return notices.findAllByOrderBySentAtDesc().stream().map(NoticeResponse::from).toList();
    }

    @GetMapping("/{claimId}")
    public NoticeResponse get(@PathVariable UUID claimId) {
        return notices.findByClaimId(claimId)
                .map(NoticeResponse::from)
                .orElseThrow(() -> new NoticeNotFoundException(claimId));
    }
}
