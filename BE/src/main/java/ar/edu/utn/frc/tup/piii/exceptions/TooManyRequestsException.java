package ar.edu.utn.frc.tup.piii.exceptions;

/**
 * Thrown when a client exceeds a rate limit (HTTP 429), e.g. too many redeem-code attempts.
 */
public class TooManyRequestsException extends RuntimeException {
    public TooManyRequestsException(String message) {
        super(message);
    }
}
