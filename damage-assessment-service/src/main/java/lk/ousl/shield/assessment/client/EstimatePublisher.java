package lk.ousl.shield.assessment.client;

import lk.ousl.shield.assessment.dto.ClaimMessage;

public interface EstimatePublisher {

    void publish(ClaimMessage message);
}
