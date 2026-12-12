package lk.ousl.shield.policy.controller;

import jakarta.validation.Valid;
import java.util.List;
import lk.ousl.shield.policy.dto.CreatePolicyRequest;
import lk.ousl.shield.policy.dto.PolicyResponse;
import lk.ousl.shield.policy.service.PolicyService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/policies")
public class PolicyController {

    private final PolicyService policies;

    public PolicyController(PolicyService policies) {
        this.policies = policies;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PolicyResponse create(@Valid @RequestBody CreatePolicyRequest request) {
        return policies.create(request);
    }

    @GetMapping
    public List<PolicyResponse> list() {
        return policies.list();
    }

    @GetMapping("/{policyNumber}")
    public PolicyResponse get(@PathVariable String policyNumber) {
        return policies.get(policyNumber);
    }
}
