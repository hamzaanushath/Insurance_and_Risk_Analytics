package lk.ousl.shield.policy.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.ousl.shield.policy.model.PolicyStatus;

public record CreatePolicyRequest(
        @NotBlank @Size(max = 32) String policyNumber,
        @NotBlank String holderName,
        @NotBlank String vehicleRegistration,
        @NotNull PolicyStatus status,
        @NotNull @DecimalMin("0.00") BigDecimal coverLimit,
        @NotNull @DecimalMin("0.00") BigDecimal deductible) {
}
