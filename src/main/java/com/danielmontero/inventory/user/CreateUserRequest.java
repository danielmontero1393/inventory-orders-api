package com.danielmontero.inventory.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
		@NotBlank @Email @Size(max = 254) String email,
		@NotBlank @Size(min = PasswordPolicy.MIN_LENGTH, max = PasswordPolicy.MAX_BYTES) String password,
		@NotNull Role role) {

	// Records print all their fields by default. Hide the password in case a request is ever logged.
	@Override
	public String toString() {
		return "CreateUserRequest[email=%s, password=<hidden>, role=%s]".formatted(email, role);
	}

}
