package com.danielmontero.inventory.common;

/** The request breaks a rule that field validation alone cannot express. Mapped to HTTP 400. */
public class InvalidRequestException extends RuntimeException {

	public InvalidRequestException(String message) {
		super(message);
	}

}
