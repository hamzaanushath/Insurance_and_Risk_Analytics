package lk.ousl.shield.assessment.client;

import lk.ousl.shield.assessment.model.DamageEstimate;

public interface DamageVision {

    DamageEstimate inspect(byte[] image);
}
