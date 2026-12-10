package lk.ousl.shield.intake.exception;

public class EmptyPhotoException extends RuntimeException {

    public EmptyPhotoException() {
        super("An accident photo is required");
    }
}
