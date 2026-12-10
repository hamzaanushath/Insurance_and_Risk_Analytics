package lk.ousl.shield.intake.exception;

public class PolicyNotCoveredException extends RuntimeException {

    public PolicyNotCoveredException(String policyNumber) {
        super("Policy is not active: " + policyNumber);
    }
}
