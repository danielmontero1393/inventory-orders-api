package com.danielmontero.inventory.common;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns exceptions into consistent JSON error responses for every controller.
 * Responses use the standard "problem details" format (RFC 9457).
 * The parent class already handles Spring's own errors, such as malformed JSON or an unsupported method.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(ResourceNotFoundException.class)
	ProblemDetail handleNotFound(ResourceNotFoundException ex) {
		return problem(HttpStatus.NOT_FOUND, "Resource not found", ex.getMessage());
	}

	@ExceptionHandler(ConflictException.class)
	ProblemDetail handleConflict(ConflictException ex) {
		return problem(HttpStatus.CONFLICT, "Conflict", ex.getMessage());
	}

	// Wrong email or wrong password at sign-in. The message is the same for both,
	// so the response does not reveal which accounts exist.
	@ExceptionHandler(BadCredentialsException.class)
	ProblemDetail handleBadCredentials(BadCredentialsException ex) {
		return problem(HttpStatus.UNAUTHORIZED, "Unauthorized", "Invalid email or password.");
	}

	// Sign-in could not be checked at all, for example because the database is unreachable.
	// Without this handler Spring Security would answer 401, hiding an outage behind "not authenticated".
	@ExceptionHandler(AuthenticationServiceException.class)
	ProblemDetail handleAuthenticationOutage(AuthenticationServiceException ex) {
		log.error("Sign-in failed because of an internal error", ex);
		return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Internal error",
				"The request could not be processed. Try again later.");
	}

	@ExceptionHandler(InvalidRequestException.class)
	ProblemDetail handleInvalidRequest(InvalidRequestException ex) {
		return problem(HttpStatus.BAD_REQUEST, "Validation failed", ex.getMessage());
	}

	// Two requests changed the same row at once (see @Version on Product). The client should retry.
	@ExceptionHandler(OptimisticLockingFailureException.class)
	ProblemDetail handleOptimisticLock(OptimisticLockingFailureException ex) {
		return problem(HttpStatus.CONFLICT, "Conflict",
				"The resource was modified by another request. Reload it and try again.");
	}

	// A database constraint rejected the change, for example deleting a product that orders still reference.
	@ExceptionHandler(DataIntegrityViolationException.class)
	ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
		return problem(HttpStatus.CONFLICT, "Conflict",
				"The operation conflicts with existing data, for example a resource that is still referenced.");
	}

	// The client asked to sort by a field that does not exist, for example ?sort=color.
	@ExceptionHandler(PropertyReferenceException.class)
	ProblemDetail handleUnknownSortField(PropertyReferenceException ex) {
		return problem(HttpStatus.BAD_REQUEST, "Invalid request",
				"Unknown field '%s' in sort parameter.".formatted(ex.getPropertyName()));
	}

	// Bean Validation failed on a request body: list every invalid field and why.
	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		Map<String, String> errors = new LinkedHashMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));

		ProblemDetail body = problem(HttpStatus.BAD_REQUEST, "Validation failed",
				"One or more fields are invalid.");
		body.setProperty("errors", errors);
		return handleExceptionInternal(ex, body, headers, HttpStatus.BAD_REQUEST, request);
	}

	private static ProblemDetail problem(HttpStatus status, String title, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		return problem;
	}

}
