package lk.ousl.shield.assessment.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class DamageRulesTest {

    private final DamageRules rules = new DamageRules();

    @Test
    void glassIsAHighBand() {
        var estimate = rules.fromLabels(List.of("Windshield", "Glass"));
        assertThat(estimate.severity()).isEqualTo("HIGH");
        assertThat(estimate.costBand()).isEqualTo("LKR 200000-500000");
    }

    @Test
    void aScratchIsALowBand() {
        var estimate = rules.fromLabels(List.of("Scratch"));
        assertThat(estimate.severity()).isEqualTo("LOW");
        assertThat(estimate.costBand()).isEqualTo("LKR 25000-75000");
    }

    @Test
    void aBumperDentIsModerate() {
        var estimate = rules.fromLabels(List.of("Bumper", "Dent"));
        assertThat(estimate.severity()).isEqualTo("MODERATE");
        assertThat(estimate.costBand()).isEqualTo("LKR 75000-200000");
    }
}
