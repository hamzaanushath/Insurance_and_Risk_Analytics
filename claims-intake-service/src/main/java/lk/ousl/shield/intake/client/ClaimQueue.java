package lk.ousl.shield.intake.client;

import lk.ousl.shield.intake.dto.ClaimMessage;

public interface ClaimQueue {

    void send(ClaimMessage message);
}
