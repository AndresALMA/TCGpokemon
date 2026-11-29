package ar.edu.utn.frc.tup.piii.exceptions;

/** Request lacks a valid session (HTTP 401). */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
