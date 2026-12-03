package com.danielmontero.inventory.user;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PasswordPolicyTests {

	@Test
	void acceptsPasswordsWithinTheLimits() {
		assertThat(PasswordPolicy.isAcceptable("twelve-chars")).isTrue();
		assertThat(PasswordPolicy.isAcceptable("a".repeat(72))).isTrue();
	}

	@Test
	void rejectsPasswordsThatAreMissingTooShortOrTooLong() {
		assertThat(PasswordPolicy.isAcceptable(null)).isFalse();
		assertThat(PasswordPolicy.isAcceptable("eleven-char")).isFalse();
		assertThat(PasswordPolicy.isAcceptable("a".repeat(73))).isFalse();
		// 30 characters, 90 bytes.
		assertThat(PasswordPolicy.isAcceptable("€".repeat(30))).isFalse();
	}

}
