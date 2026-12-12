package lk.ousl.shield.record.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lk.ousl.shield.record.dto.ClaimResponse;
import lk.ousl.shield.record.dto.CreateClaimRequest;
import lk.ousl.shield.record.dto.UpdateClaimRequest;
import lk.ousl.shield.record.model.ClaimStatus;
import lk.ousl.shield.record.service.ClaimRecordService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/records")
public class ClaimRecordController {

    private final ClaimRecordService claims;

    public ClaimRecordController(ClaimRecordService claims) {
        this.claims = claims;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClaimResponse create(@Valid @RequestBody CreateClaimRequest request) {
        return claims.create(request);
    }

    @PutMapping("/{claimId}")
    public ClaimResponse update(@PathVariable UUID claimId, @Valid @RequestBody UpdateClaimRequest request) {
        return claims.update(claimId, request);
    }

    @GetMapping("/{claimId}")
    public ClaimResponse get(@PathVariable UUID claimId) {
        return claims.get(claimId);
    }

    @GetMapping
    public List<ClaimResponse> list(@RequestParam(required = false) ClaimStatus status) {
        if (status == null) {
            return claims.all();
        }
        return claims.byStatus(status);
    }
}
