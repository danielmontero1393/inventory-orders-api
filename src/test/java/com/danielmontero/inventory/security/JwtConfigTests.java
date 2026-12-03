package com.danielmontero.inventory.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.util.Arrays;
import java.util.Base64;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.Test;

/**
 * Rules for the signing key. Plain unit tests: no Spring, no database.
 */
class JwtConfigTests {

	@Test
	void usesTheConfiguredKey() {
		byte[] key = new byte[32];
		Arrays.fill(key, (byte) 7);

		SecretKey signingKey = JwtConfig.signingKey(Base64.getEncoder().encodeToString(key));

		assertThat(signingKey.getEncoded()).isEqualTo(key);
	}

	@Test
	void createsARandomKeyWhenNoneIsConfigured() {
		SecretKey first = JwtConfig.signingKey("");
		SecretKey second = JwtConfig.signingKey(null);

		assertThat(first.getEncoded()).hasSize(JwtConfig.MIN_KEY_BYTES);
		assertThat(first.getEncoded()).isNotEqualTo(second.getEncoded());
	}

	@Test
	void refusesToStartWithAShortKey() {
		String shortKey = Base64.getEncoder().encodeToString("too-short".getBytes());

		assertThatIllegalStateException().isThrownBy(() -> JwtConfig.signingKey(shortKey))
			.withMessageContaining("at least 32 bytes");
	}

	@Test
	void refusesToStartWithAKeyThatIsNotBase64AndDoesNotEchoIt() {
		String notBase64 = "this is !!! not base64 ***";

		assertThatIllegalStateException().isThrownBy(() -> JwtConfig.signingKey(notBase64))
			.withMessageContaining("Base64")
			.withMessageNotContaining("!!!");
	}

}
