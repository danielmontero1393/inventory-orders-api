package com.danielmontero.inventory.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Makes 401 and 403 responses use the same JSON error format as the rest of the API.
 * These errors happen in the security filters, before any controller runs,
 * so GlobalExceptionHandler never sees them.
 */
final class ProblemResponses {

	private ProblemResponses() {
	}

	/** 401: no token, or a token that is invalid or expired. */
	static AuthenticationEntryPoint unauthorized() {
		return (request, response, ex) -> {
			// Standard header that tells clients this API expects a Bearer token (RFC 6750).
			// It says whether a token was sent and rejected, but not why: details would only help an attacker.
			boolean tokenRejected = ex instanceof InvalidBearerTokenException;
			response.setHeader(HttpHeaders.WWW_AUTHENTICATE, tokenRejected ? "Bearer error=\"invalid_token\"" : "Bearer");
			write(response, HttpStatus.UNAUTHORIZED, "Unauthorized",
					"Authentication is required. Send a valid Bearer token.");
		};
	}

	/** 403: the token is valid but the account's role does not allow the operation. */
	static AccessDeniedHandler forbidden() {
		return (request, response, ex) -> write(response, HttpStatus.FORBIDDEN, "Forbidden",
				"You do not have permission to perform this operation.");
	}

	// The texts are fixed constants, never user input, so building the JSON by hand is safe.
	private static void write(HttpServletResponse response, HttpStatus status, String title, String detail)
			throws IOException {
		response.setStatus(status.value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.getWriter()
			.write("{\"title\":\"%s\",\"status\":%d,\"detail\":\"%s\"}".formatted(title, status.value(), detail));
	}

}
