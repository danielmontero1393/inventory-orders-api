package com.danielmontero.inventory.common;

/** The request is valid but clashes with the current state of the data. Mapped to HTTP 409. */
public class ConflictException extends RuntimeException {

	public ConflictException(String message) {
		super(message);
	}

}
