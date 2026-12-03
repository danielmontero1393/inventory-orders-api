package com.danielmontero.inventory.user;

import java.nio.charset.StandardCharsets;

/**
 * Password length rules, in one place.
 */
public final class PasswordPolicy {

	/** Long passwords resist guessing far better than short "complex" ones. */
	public static final int MIN_LENGTH = 12;

	/** bcrypt only uses the first 72 bytes of a password, so longer ones are rejected instead of silently cut. */
	public static final int MAX_BYTES = 72;

	private PasswordPolicy() {
	}

	public static boolean isAcceptable(String password) {
		return password != null && password.length() >= MIN_LENGTH
				&& password.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES;
	}

}
