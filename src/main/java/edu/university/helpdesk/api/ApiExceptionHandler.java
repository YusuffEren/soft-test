package edu.university.helpdesk.api;

import edu.university.helpdesk.domain.InvalidStateTransitionException;
import edu.university.helpdesk.domain.ReopenLimitExceededException;
import edu.university.helpdesk.domain.ResolutionNoteRequiredException;
import edu.university.helpdesk.domain.TicketNotFoundException;
import edu.university.helpdesk.domain.TicketValidationException;
import edu.university.helpdesk.domain.UnauthorizedTransitionException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Maps domain exceptions to the HTTP status codes and error codes of Form-Based Spec #1 (closes OI-04).
 * Every rejection happens before the ticket is mutated, so no error response leaves a state change behind.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ResolutionNoteRequiredException.class)
    ResponseEntity<ApiError> resolutionNoteRequired(ResolutionNoteRequiredException ex) {
        return error(HttpStatus.BAD_REQUEST, "RESOLUTION_NOTE_REQUIRED", ex.getMessage());
    }

    @ExceptionHandler(TicketValidationException.class)
    ResponseEntity<ApiError> validation(TicketValidationException ex) {
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", ex.getMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<ApiError> malformedRequest(Exception ex) {
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Malformed request: check field names and enum values");
    }

    @ExceptionHandler(UnauthorizedTransitionException.class)
    ResponseEntity<ApiError> unauthorized(UnauthorizedTransitionException ex) {
        return error(HttpStatus.FORBIDDEN, "UNAUTHORIZED_TRANSITION", ex.getMessage());
    }

    @ExceptionHandler(InvalidStateTransitionException.class)
    ResponseEntity<ApiError> invalidTransition(InvalidStateTransitionException ex) {
        return error(HttpStatus.CONFLICT, "INVALID_STATE_TRANSITION", ex.getMessage());
    }

    // Kept distinct from INVALID_STATE_TRANSITION so clients can advise manager escalation (Scenario 3).
    @ExceptionHandler(ReopenLimitExceededException.class)
    ResponseEntity<ApiError> reopenLimit(ReopenLimitExceededException ex) {
        return error(HttpStatus.CONFLICT, "REOPEN_LIMIT_EXCEEDED", ex.getMessage());
    }

    @ExceptionHandler(TicketNotFoundException.class)
    ResponseEntity<ApiError> notFound(TicketNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "TICKET_NOT_FOUND", ex.getMessage());
    }

    // R-07: another request changed the same ticket first; the client should reload and retry.
    @ExceptionHandler(OptimisticLockingFailureException.class)
    ResponseEntity<ApiError> concurrentUpdate(OptimisticLockingFailureException ex) {
        return error(HttpStatus.CONFLICT, "CONCURRENT_UPDATE",
                "The ticket was changed by another request; reload it and try again");
    }

    // Safety net: a database constraint (e.g. column length) must never surface as a 500. Domain validation
    // (InputLimits) normally rejects such input first. The SQL detail is not returned to the client (SR-12).
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> dataIntegrity(DataIntegrityViolationException ex) {
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Request violates a data constraint");
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new ApiError(code, message));
    }
}
