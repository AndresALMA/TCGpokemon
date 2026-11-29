package ar.edu.utn.frc.tup.piii.exceptions;

/** Authenticated player is not allowed to act on the claimed identity or resource (HTTP 403). */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
