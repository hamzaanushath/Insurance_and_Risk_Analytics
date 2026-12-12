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
        if (policies.existsById(request.policyNumber())) {
            throw new PolicyAlreadyExistsException(request.policyNumber());
        }
        Policy saved = policies.save(new Policy(
                request.policyNumber(),
                request.holderName(),
                request.vehicleRegistration(),
                request.status(),
                request.coverLimit(),
                request.deductible()));
        return PolicyResponse.from(saved);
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
