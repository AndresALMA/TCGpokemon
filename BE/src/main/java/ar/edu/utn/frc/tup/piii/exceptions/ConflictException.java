package ar.edu.utn.frc.tup.piii.exceptions;

/**
 * Thrown when a request conflicts with the current resource state (HTTP 409), e.g. trying to join a
 * game that is no longer WAITING. Distinct from {@link RuleViolationException} (422, a domain-rule
 * violation) and {@link InvalidTurnException} (409, acting out of turn/phase).
 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
