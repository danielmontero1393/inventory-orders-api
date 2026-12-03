package com.danielmontero.inventory.auth;

import com.danielmontero.inventory.user.PasswordPolicy;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
		@NotBlank @Size(max = 254) String email,
		@NotBlank @Size(max = PasswordPolicy.MAX_BYTES) String password) {

	@Override
	public String toString() {
		return "LoginRequest[email=%s, password=<hidden>]".formatted(email);
	}

}
