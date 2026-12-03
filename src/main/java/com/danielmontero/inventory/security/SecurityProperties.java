package com.danielmontero.inventory.security;

import java.time.Duration;

import org.hibernate.validator.constraints.time.DurationMax;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Typed view of the "app.security" settings in application.yaml.
 */
@Validated
@ConfigurationProperties("app.security")
public record SecurityProperties(@Valid @NotNull Jwt jwt, @Valid @NotNull Admin admin) {

	public record Jwt(String secret, @NotBlank String issuer,
			// Short-lived on purpose: a token cannot be revoked, so its lifetime limits the damage if it leaks.
			@NotNull @DurationMin(minutes = 1) @DurationMax(hours = 24) Duration accessTokenTtl) {

		// Keep the signing key out of logs and error messages.
		@Override
		public String toString() {
			return "Jwt[secret=<hidden>, issuer=%s, accessTokenTtl=%s]".formatted(issuer, accessTokenTtl);
		}

	}

	public record Admin(String email, String password) {

		@Override
		public String toString() {
			return "Admin[email=%s, password=<hidden>]".formatted(email);
		}

	}

}
