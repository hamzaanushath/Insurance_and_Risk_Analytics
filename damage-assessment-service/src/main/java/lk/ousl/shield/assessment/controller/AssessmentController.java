package lk.ousl.shield.assessment.controller;

import java.util.List;
import lk.ousl.shield.assessment.model.DamageEstimate;
import lk.ousl.shield.assessment.service.DamageRules;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AssessmentController {

    private final DamageRules rules;

    public AssessmentController(DamageRules rules) {
        this.rules = rules;
    }

    @GetMapping("/api/assessment/preview")
    public DamageEstimate preview(@RequestParam(defaultValue = "bumper,dent") String labels) {
        return rules.fromLabels(List.of(labels.split(",")));
    }
}
