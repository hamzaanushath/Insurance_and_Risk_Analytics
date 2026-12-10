package lk.ousl.shield.policy.dto;

import java.math.BigDecimal;
import lk.ousl.shield.policy.model.Policy;
import lk.ousl.shield.policy.model.PolicyStatus;

public record PolicyResponse(
        String policyNumber,
        String holderName,
        String vehicleRegistration,
        PolicyStatus status,
        BigDecimal coverLimit,
        BigDecimal deductible) {

    public static PolicyResponse from(Policy policy) {
        return new PolicyResponse(
                policy.getPolicyNumber(),
                policy.getHolderName(),
                policy.getVehicleRegistration(),
                policy.getStatus(),
                policy.getCoverLimit(),
                policy.getDeductible());
    }
}
