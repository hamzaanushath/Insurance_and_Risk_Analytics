package lk.ousl.shield.policy.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "policies")
public class Policy {

    @Id
    @Column(length = 32)
    private String policyNumber;

    private String holderName;
    private String vehicleRegistration;

    @Enumerated(EnumType.STRING)
    private PolicyStatus status;

    private BigDecimal coverLimit;
    private BigDecimal deductible;

    protected Policy() {
    }

    public Policy(String policyNumber, String holderName, String vehicleRegistration,
                  PolicyStatus status, BigDecimal coverLimit, BigDecimal deductible) {
        this.policyNumber = policyNumber;
        this.holderName = holderName;
        this.vehicleRegistration = vehicleRegistration;
        this.status = status;
        this.coverLimit = coverLimit;
        this.deductible = deductible;
    }

    public String getPolicyNumber() {
        return policyNumber;
    }

    public String getHolderName() {
        return holderName;
    }

    public String getVehicleRegistration() {
        return vehicleRegistration;
    }

    public PolicyStatus getStatus() {
        return status;
    }

    public BigDecimal getCoverLimit() {
        return coverLimit;
    }

    public BigDecimal getDeductible() {
        return deductible;
    }
}
