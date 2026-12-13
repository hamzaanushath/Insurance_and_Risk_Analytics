package lk.ousl.shield.gateway.exception;

public class SignInRejectedException extends RuntimeException {

    public SignInRejectedException() {
        super("User ID or password is not recognised");
    }
}
