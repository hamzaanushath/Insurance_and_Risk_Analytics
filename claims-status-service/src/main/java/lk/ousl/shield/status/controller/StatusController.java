package lk.ousl.shield.status.controller;

import java.util.List;
import java.util.UUID;
import lk.ousl.shield.status.dto.ClaimStatusResponse;
import lk.ousl.shield.status.service.StatusService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StatusController {

    private final StatusService status;

    public StatusController(StatusService status) {
        this.status = status;
    }

    @GetMapping("/api/claims")
    public List<ClaimStatusResponse> list() {
        return status.list();
    }

    @GetMapping("/api/claims/{claimId}")
    public ClaimStatusResponse get(@PathVariable UUID claimId) {
        return status.get(claimId);
    }
}
