package lk.ousl.shield.notification.exception;

import java.util.UUID;

public class NoticeNotFoundException extends RuntimeException {

    public NoticeNotFoundException(UUID claimId) {
        super("Notification not found for claim " + claimId);
    }
}
