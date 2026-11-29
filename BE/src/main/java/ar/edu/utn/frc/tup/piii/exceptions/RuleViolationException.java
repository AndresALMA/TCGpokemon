package ar.edu.utn.frc.tup.piii.exceptions;

public class RuleViolationException extends RuntimeException {
    public RuleViolationException(String message) {
        super(message);
    }

    public RuleViolationException(String message, Throwable cause) {
        super(message, cause);
    }
}
