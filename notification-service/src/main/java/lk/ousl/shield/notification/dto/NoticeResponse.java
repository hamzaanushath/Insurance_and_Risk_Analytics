package lk.ousl.shield.notification.dto;

import java.time.Instant;
import java.util.UUID;
import lk.ousl.shield.notification.model.ClaimNotice;

public record NoticeResponse(UUID id, UUID claimId, String channel, String message, Instant sentAt) {

    public static NoticeResponse from(ClaimNotice notice) {
        return new NoticeResponse(notice.getId(), notice.getClaimId(), notice.getChannel(), notice.getMessage(), notice.getSentAt());
    }
}
