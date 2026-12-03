package co.riwi.productos_api.domain.exception;

public class InvalidImageException extends RuntimeException {

    public enum Reason {
        EMPTY,
        SIZE_EXCEEDED,
        UNSUPPORTED_TYPE,
        INVALID_CONTENT
    }

    private final Reason reason;

    public InvalidImageException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
