package lk.ousl.shield.gateway.exception;

public class UnknownRouteException extends RuntimeException {

    public UnknownRouteException(String path) {
        super("No route for " + path);
    }
}
