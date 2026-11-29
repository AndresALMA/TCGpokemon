package ar.edu.utn.frc.tup.piii.exceptions;

import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.dtos.common.ValidationErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleGenericException_shouldNotExposeInternalExceptionMessage() {
        ResponseEntity<ErrorApi> response = handler.handleGenericException(
                new IllegalStateException("database password leaked")
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("Internal server error", response.getBody().getMessage());
    }

    @Test
    void handleInvalidTurnException_shouldReturnConflict() {
        ResponseEntity<ErrorApi> response = handler.handleInvalidTurnException(
                new InvalidTurnException("Not your turn"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Not your turn", response.getBody().getMessage());
    }

    @Test
    void handleConflictException_shouldReturnConflict() {
        ResponseEntity<ErrorApi> response = handler.handleConflictException(
                new ConflictException("Game is not joinable"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Game is not joinable", response.getBody().getMessage());
    }

    @Test
    void handleRuleViolationException_shouldReturnUnprocessableEntity() {
        ResponseEntity<ErrorApi> response = handler.handleRuleViolationException(
                new RuleViolationException("Only 4 copies allowed"));

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, response.getStatusCode());
        assertEquals("Only 4 copies allowed", response.getBody().getMessage());
    }

    @Test
    void handleDataIntegrityViolation_shouldReturn409WithFixedMessage() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException("constraint violation");

        ResponseEntity<ErrorApi> response = handler.handleDataIntegrityViolation(ex);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(409, response.getBody().getStatus());
        assertEquals("Operation not allowed: resource is referenced by another entity", response.getBody().getMessage());
    }

    @Test
    void handleOptimisticLock_shouldReturn409WithRetryMessage() {
        ObjectOptimisticLockingFailureException ex = mock(ObjectOptimisticLockingFailureException.class);

        ResponseEntity<ErrorApi> response = handler.handleOptimisticLock(ex);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(409, response.getBody().getStatus());
        assertEquals("The game was modified concurrently; please retry", response.getBody().getMessage());
    }

    @Test
    void handleResourceNotFoundException_shouldReturn404() {
        ResourceNotFoundException ex = new ResourceNotFoundException("Game not found: abc");

        ResponseEntity<ErrorApi> response = handler.handleResourceNotFoundException(ex);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(404, response.getBody().getStatus());
        assertEquals("Game not found: abc", response.getBody().getMessage());
    }

    @Test
    void handleValidationException_shouldReturn400WithFieldErrors() {
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fieldError = new FieldError("obj", "deckId", null, false, null, null, "must not be null");
        when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError));

        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        when(ex.getBindingResult()).thenReturn(bindingResult);

        ResponseEntity<ValidationErrorResponse> response = handler.handleValidationException(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(400, response.getBody().getStatus());
        assertEquals("Validation failed", response.getBody().getMessage());
        assertEquals(1, response.getBody().getErrors().size());
        assertEquals("deckId", response.getBody().getErrors().get(0).getField());
        assertEquals("must not be null", response.getBody().getErrors().get(0).getMessage());
    }

    @Test
    void handleTypeMismatchException_whenRequiredTypeIsNull_shouldReturnBadRequestWithoutThrowing() {
        MethodArgumentTypeMismatchException exception = mock(MethodArgumentTypeMismatchException.class);
        when(exception.getName()).thenReturn("hp");
        when(exception.getRequiredType()).thenReturn(null);

        ResponseEntity<ErrorApi> response = handler.handleTypeMismatchException(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid parameter: hp. Expected type: unknown", response.getBody().getMessage());
    }

    @Test
    void handleTypeMismatchException_whenRequiredTypeIsInteger_includesTypeInMessage() {
        MethodArgumentTypeMismatchException exception = mock(MethodArgumentTypeMismatchException.class);
        when(exception.getName()).thenReturn("level");
        when(exception.getRequiredType()).thenAnswer(inv -> Integer.class);

        ResponseEntity<ErrorApi> response = handler.handleTypeMismatchException(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid parameter: level. Expected type: Integer", response.getBody().getMessage());
    }

    @Test
    void handleBadRequestException_shouldReturn400() {
        ResponseEntity<ErrorApi> response = handler.handleBadRequestException(
                new BadRequestException("invalid deck size"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("invalid deck size", response.getBody().getMessage());
    }

    @Test
    void handleUnauthorizedException_shouldReturn401() {
        ResponseEntity<ErrorApi> response = handler.handleUnauthorizedException(
                new UnauthorizedException("No session found"));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("No session found", response.getBody().getMessage());
    }

    @Test
    void handleForbiddenException_shouldReturn403() {
        ResponseEntity<ErrorApi> response = handler.handleForbiddenException(
                new ForbiddenException("Access denied"));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals("Access denied", response.getBody().getMessage());
    }

    @Test
    void handleTooManyRequestsException_shouldReturn429() {
        ResponseEntity<ErrorApi> response = handler.handleTooManyRequestsException(
                new TooManyRequestsException("Too many redeem attempts"));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, response.getStatusCode());
        assertEquals("Too many redeem attempts", response.getBody().getMessage());
    }

    @Test
    void handleIllegalArgumentException_shouldReturn400() {
        ResponseEntity<ErrorApi> response = handler.handleIllegalArgumentException(
                new IllegalArgumentException("Invalid enum value: UNKNOWN"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid enum value: UNKNOWN", response.getBody().getMessage());
    }

    @Test
    void handleHttpMessageNotReadable_shouldReturn400WithCause() {
        HttpMessageNotReadableException ex = mock(HttpMessageNotReadableException.class);
        RuntimeException cause = new RuntimeException("unexpected character at position 5");
        when(ex.getMostSpecificCause()).thenReturn(cause);

        ResponseEntity<ErrorApi> response = handler.handleHttpMessageNotReadable(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Malformed request body: unexpected character at position 5",
                response.getBody().getMessage());
    }

    @Test
    void handleExternalApiException_withHttpClientError_shouldReturn503() {
        HttpClientErrorException ex = HttpClientErrorException.create(
                HttpStatus.BAD_GATEWAY, "Bad Gateway", null, null, null);

        ResponseEntity<ErrorApi> response = handler.handleExternalApiException(ex);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals("External API unavailable. Please try again later.", response.getBody().getMessage());
    }

    @Test
    void handleExternalApiException_withHttpServerError_shouldReturn503() {
        HttpServerErrorException ex = HttpServerErrorException.create(
                HttpStatus.INTERNAL_SERVER_ERROR, "Server Error", null, null, null);

        ResponseEntity<ErrorApi> response = handler.handleExternalApiException(ex);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals("External API unavailable. Please try again later.", response.getBody().getMessage());
    }
}
