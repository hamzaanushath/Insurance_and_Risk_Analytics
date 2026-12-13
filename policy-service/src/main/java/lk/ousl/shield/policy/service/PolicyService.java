package lk.ousl.shield.policy.service;

import java.util.List;
import lk.ousl.shield.policy.dto.CreatePolicyRequest;
import lk.ousl.shield.policy.dto.PolicyResponse;
import lk.ousl.shield.policy.exception.PolicyAlreadyExistsException;
import lk.ousl.shield.policy.exception.PolicyNotFoundException;
import lk.ousl.shield.policy.model.Policy;
import lk.ousl.shield.policy.repository.PolicyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PolicyService {

    private final PolicyRepository policies;

    public PolicyService(PolicyRepository policies) {
        this.policies = policies;
    }

    @Transactional
    public PolicyResponse create(CreatePolicyRequest request) {
        String policyNumber = nextPolicyNumber();
        if (policies.existsById(policyNumber)) {
            throw new PolicyAlreadyExistsException(policyNumber);
        }
        Policy saved = policies.save(new Policy(
                policyNumber,
                request.holderName(),
                request.vehicleRegistration(),
                request.status(),
                request.coverLimit(),
                request.deductible()));
        return PolicyResponse.from(saved);
    }

    private String nextPolicyNumber() {
        long highest = 10000;
        for (String number : policies.policyNumbers()) {
            if (number != null && number.startsWith("SM-")) {
                String suffix = number.substring(3);
                if (!suffix.isEmpty() && suffix.chars().allMatch(Character::isDigit)) {
                    highest = Math.max(highest, Long.parseLong(suffix));
                }
            }
        }
        return "SM-" + (highest + 1);
    }

    public List<PolicyResponse> list() {
        return policies.findAll().stream().map(PolicyResponse::from).toList();
    }

    public PolicyResponse get(String policyNumber) {
        return policies.findById(policyNumber)
                .map(PolicyResponse::from)
                .orElseThrow(() -> new PolicyNotFoundException(policyNumber));
    }
}
