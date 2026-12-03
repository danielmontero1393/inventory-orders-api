package com.danielmontero.inventory.security;

import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

/**
 * Creates the key that signs tokens, the encoder that issues them, and the decoder that verifies them.
 */
@Configuration
class JwtConfig {

	private static final Logger log = LoggerFactory.getLogger(JwtConfig.class);

	/** HS256 needs a key of at least 256 bits. */
	static final int MIN_KEY_BYTES = 32;

	private static final String KEY_ALGORITHM = "HmacSHA256";

	@Bean
	SecretKey jwtSigningKey(SecurityProperties properties) {
		return signingKey(properties.jwt().secret());
	}

	static SecretKey signingKey(String configuredSecret) {
		if (configuredSecret == null || configuredSecret.isBlank()) {
			byte[] random = new byte[MIN_KEY_BYTES];
			new SecureRandom().nextBytes(random);
			log.warn("JWT_SECRET is not set: using a random signing key. Tokens will stop working when the "
					+ "application restarts, and will not work across several instances. Set JWT_SECRET in production.");
			return new SecretKeySpec(random, KEY_ALGORITHM);
		}

		byte[] key;
		try {
			key = Base64.getDecoder().decode(configuredSecret.strip());
		}
		catch (IllegalArgumentException ex) {
			// Do not include the exception: its message could echo part of the secret.
			throw new IllegalStateException("JWT_SECRET must be Base64-encoded. Generate one with: openssl rand -base64 32");
		}
		if (key.length < MIN_KEY_BYTES) {
			throw new IllegalStateException(
					"JWT_SECRET must decode to at least %d bytes. Generate one with: openssl rand -base64 32"
						.formatted(MIN_KEY_BYTES));
		}
		return new SecretKeySpec(key, KEY_ALGORITHM);
	}

	@Bean
	JwtEncoder jwtEncoder(SecretKey jwtSigningKey) {
		return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSigningKey));
	}

	@Bean
	JwtDecoder jwtDecoder(SecretKey jwtSigningKey, SecurityProperties properties) {
		// Accept HS256 only. Tokens that claim another algorithm, or none, are rejected.
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSigningKey)
			.macAlgorithm(MacAlgorithm.HS256)
			.build();
		// Besides the signature, check the expiry time and that this API issued the token.
		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
				JwtValidators.createDefaultWithIssuer(properties.jwt().issuer()), JwtConfig::requireExpiryAndSubject));
		return decoder;
	}

	/** A token without an expiry would be valid forever, so it is rejected even if correctly signed. */
	private static OAuth2TokenValidatorResult requireExpiryAndSubject(Jwt jwt) {
		if (jwt.getExpiresAt() == null || jwt.getSubject() == null || jwt.getSubject().isBlank()) {
			return OAuth2TokenValidatorResult
				.failure(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "A required claim is missing", null));
		}
		return OAuth2TokenValidatorResult.success();
	}

}
