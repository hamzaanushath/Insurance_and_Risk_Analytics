package lk.ousl.shield.policy.exception;

public class PolicyAlreadyExistsException extends RuntimeException {

    public PolicyAlreadyExistsException(String policyNumber) {
        super("Policy already exists: " + policyNumber);
    }
}
