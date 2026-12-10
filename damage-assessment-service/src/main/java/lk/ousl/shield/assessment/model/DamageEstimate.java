package lk.ousl.shield.assessment.model;

import java.util.List;

public record DamageEstimate(List<String> labels, String severity, String costBand) {

    public String labelText() {
        return String.join(",", labels);
    }
}
