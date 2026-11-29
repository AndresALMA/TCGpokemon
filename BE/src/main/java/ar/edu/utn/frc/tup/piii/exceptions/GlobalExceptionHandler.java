package ar.edu.utn.frc.tup.piii.exceptions;

import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.dtos.common.ValidationErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ErrorApi> handleBadRequestException(BadRequestException e) {
        ErrorApi error = buildError(e.getMessage(), HttpStatus.BAD_REQUEST);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorApi> handleResourceNotFoundException(ResourceNotFoundException e) {
        ErrorApi error = buildError(e.getMessage(), HttpStatus.NOT_FOUND);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    /** 401 — the request has no valid session cookie (RNF-05). */
    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ErrorApi> handleUnauthorizedException(UnauthorizedException e) {
        ErrorApi error = buildError(e.getMessage(), HttpStatus.UNAUTHORIZED);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
    }

    /** 403 — the session player tried to act as, or view as, a different player (RNF-05). */
    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ErrorApi> handleForbiddenException(ForbiddenException e) {
        ErrorApi error = buildError(e.getMessage(), HttpStatus.FORBIDDEN);
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
    }

    /** 409 — acting out of turn or in the wrong phase (C5 §5.6). */
    @ExceptionHandler(InvalidTurnException.class)
    public ResponseEntity<ErrorApi> handleInvalidTurnException(InvalidTurnException e) {
        ErrorApi error = buildError(e.getMessage(), HttpStatus.CONFLICT);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    /** 409 — request conflicts with current resource state, e.g. joining a non-WAITING game. */
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ErrorApi> handleConflictException(ConflictException e) {
        ErrorApi error = buildError(e.getMessage(), HttpStatus.CONFLICT);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    /** 429 — client exceeded a rate limit (e.g. redeem-code attempts). */
    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<ErrorApi> handleTooManyRequestsException(TooManyRequestsException e) {
        ErrorApi error = buildError(e.getMessage(), HttpStatus.TOO_MANY_REQUESTS);
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(error);
    }

    /** 422 — a domain/game rule was violated (C5 §5.6). */
    @ExceptionHandler(RuleViolationException.class)
    public ResponseEntity<ErrorApi> handleRuleViolationException(RuleViolationException e) {
        ErrorApi error = buildError(e.getMessage(), HttpStatus.UNPROCESSABLE_ENTITY);
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(error);
    }

    /** 409 — FK or unique constraint violated (e.g. deleting a deck still referenced by a game). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorApi> handleDataIntegrityViolation(DataIntegrityViolationException e) {
        ErrorApi error = buildError("Operation not allowed: resource is referenced by another entity", HttpStatus.CONFLICT);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    /** 409 — concurrent modification of the same game (optimistic lock conflict). */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorApi> handleOptimisticLock(ObjectOptimisticLockingFailureException e) {
        ErrorApi error = buildError("The game was modified concurrently; please retry", HttpStatus.CONFLICT);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationErrorResponse> handleValidationException(MethodArgumentNotValidException e) {
        List<ValidationErrorResponse.FieldError> fieldErrors = e.getBindingResult().getFieldErrors().stream()
                .map(fe -> ValidationErrorResponse.FieldError.builder()
                        .field(fe.getField())
                        .rejectedValue(fe.getRejectedValue() != null ? fe.getRejectedValue().toString() : null)
                        .message(fe.getDefaultMessage())
                        .build())
                .collect(Collectors.toList());

        ValidationErrorResponse error = ValidationErrorResponse.builder()
                .timestamp(LocalDateTime.now().toString())
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message("Validation failed")
                .errors(fieldErrors)
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    /** 400 — malformed JSON or unreadable HTTP body (e.g. null mapped to primitive field). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorApi> handleHttpMessageNotReadable(HttpMessageNotReadableException e) {
        ErrorApi error = buildError("Malformed request body: " + e.getMostSpecificCause().getMessage(), HttpStatus.BAD_REQUEST);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorApi> handleIllegalArgumentException(IllegalArgumentException e) {
        ErrorApi error = buildError(e.getMessage(), HttpStatus.BAD_REQUEST);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorApi> handleGenericException(Exception e) {
        log.error("Unhandled exception", e);
        ErrorApi error = buildError("Internal server error", HttpStatus.INTERNAL_SERVER_ERROR);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }

    @ExceptionHandler({HttpClientErrorException.class, HttpServerErrorException.class})
    public ResponseEntity<ErrorApi> handleExternalApiException(Exception e) {
        log.error("External API error: {}", e.getMessage(), e);
        ErrorApi error = buildError("External API unavailable. Please try again later.", HttpStatus.SERVICE_UNAVAILABLE);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(error);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorApi> handleTypeMismatchException(MethodArgumentTypeMismatchException e) {
        Class<?> requiredType = e.getRequiredType();
        String typeName = requiredType != null ? requiredType.getSimpleName() : "unknown";
        ErrorApi error = buildError(String.format("Invalid parameter: %s. Expected type: %s", e.getName(), typeName), HttpStatus.BAD_REQUEST);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    private ErrorApi buildError(String message, HttpStatus status) {
        return ErrorApi.builder()
                .timestamp(LocalDateTime.now().toString())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .build();
    }
}
