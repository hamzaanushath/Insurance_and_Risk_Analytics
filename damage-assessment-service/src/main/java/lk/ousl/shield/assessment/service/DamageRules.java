package lk.ousl.shield.assessment.service;

import java.util.List;
import java.util.Locale;
import lk.ousl.shield.assessment.model.DamageEstimate;
import org.springframework.stereotype.Component;

@Component
public class DamageRules {

    public DamageEstimate fromLabels(List<String> labels) {
        String text = String.join(" ", labels).toLowerCase(Locale.ROOT);
        if (contains(text, "glass", "windshield", "window")) {
            return new DamageEstimate(labels, "HIGH", "LKR 200000-500000");
        }
        if (contains(text, "scratch") && !contains(text, "bumper", "dent")) {
            return new DamageEstimate(labels, "LOW", "LKR 25000-75000");
        }
        return new DamageEstimate(labels, "MODERATE", "LKR 75000-200000");
    }

    private static boolean contains(String text, String... words) {
        for (String word : words) {
            if (text.contains(word)) {
                return true;
            }
        }
        return false;
    }
}
