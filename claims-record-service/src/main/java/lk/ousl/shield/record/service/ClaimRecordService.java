package lk.ousl.shield.record.service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lk.ousl.shield.record.dto.ClaimResponse;
import lk.ousl.shield.record.dto.CreateClaimRequest;
import lk.ousl.shield.record.dto.UpdateClaimRequest;
import lk.ousl.shield.record.exception.ClaimNotFoundException;
import lk.ousl.shield.record.model.ClaimRecord;
import lk.ousl.shield.record.model.ClaimStatus;
import lk.ousl.shield.record.repository.ClaimRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClaimRecordService {

    private final ClaimRepository claims;

    public ClaimRecordService(ClaimRepository claims) {
        this.claims = claims;
    }

    @Transactional
    public ClaimResponse create(CreateClaimRequest request) {
        return claims.findById(request.claimId())
                .map(this::numbered)
                .orElseGet(() -> numbered(new ClaimRecord(
                        request.claimId(),
                        request.policyNumber(),
                        request.s3Bucket(),
                        request.s3Key(),
                        request.submittedAt())));
    }

    @Transactional
    public ClaimResponse update(UUID claimId, UpdateClaimRequest request) {
        ClaimRecord claim = claims.findById(claimId).orElseThrow(() -> new ClaimNotFoundException(claimId));
        if (claim.getStatus() == ClaimStatus.NOTIFIED && request.status() != ClaimStatus.NOTIFIED) {
            return numbered(claim);
        }
        claim.apply(
                request.status(),
                request.labels() != null ? request.labels() : claim.getLabels(),
                request.severity() != null ? request.severity() : claim.getSeverity(),
                request.costBand() != null ? request.costBand() : claim.getCostBand(),
                Instant.now());
        return numbered(claim);
    }

    public ClaimResponse get(UUID claimId) {
        return claims.findById(claimId).map(this::numbered)
                .orElseThrow(() -> new ClaimNotFoundException(claimId));
    }

    public List<ClaimResponse> all() {
        List<ClaimRecord> rows = claims.findAllByOrderBySubmittedAtDescIdDesc();
        rows.stream()
                .sorted(Comparator.comparing(ClaimRecord::getSubmittedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(ClaimRecord::getId))
                .forEach(this::numbered);
        return rows.stream().map(ClaimResponse::from).toList();
    }

    public List<ClaimResponse> byStatus(ClaimStatus status) {
        return claims.findByStatus(status).stream().map(this::numbered).toList();
    }

    private ClaimResponse numbered(ClaimRecord claim) {
        if (claim.getClaimNumber() == null || claim.getClaimNumber().isBlank()) {
            claim.assignClaimNumber(nextClaimNumber());
            claims.save(claim);
        }
        return ClaimResponse.from(claim);
    }

    private String nextClaimNumber() {
        long highest = 10000;
        for (String number : claims.claimNumbers()) {
            if (number != null && number.startsWith("CLM-")) {
                String suffix = number.substring(4);
                if (!suffix.isEmpty() && suffix.chars().allMatch(Character::isDigit)) {
                    highest = Math.max(highest, Long.parseLong(suffix));
                }
            }
        }
        return "CLM-" + (highest + 1);
    }
}
