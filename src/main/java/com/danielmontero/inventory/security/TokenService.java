package com.danielmontero.inventory.security;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import com.danielmontero.inventory.user.Role;

/**
 * Issues signed access tokens (JWT).
 */
@Service
public class TokenService {

	private final JwtEncoder encoder;

	private final String issuer;

	private final Duration timeToLive;

	public TokenService(JwtEncoder encoder, SecurityProperties properties) {
		this.encoder = encoder;
		this.issuer = properties.jwt().issuer();
		this.timeToLive = properties.jwt().accessTokenTtl();
	}

	public IssuedToken issue(String email, Role role) {
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.issuer(issuer)
			.subject(email)
			.issuedAt(now)
			.expiresAt(now.plus(timeToLive))
			.id(UUID.randomUUID().toString())
			.claim(SecurityConfig.ROLES_CLAIM, List.of(role.name()))
			.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

		String value = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new IssuedToken(value, timeToLive.toSeconds());
	}

	public record IssuedToken(String value, long expiresInSeconds) {

		// Never print the token itself.
		@Override
		public String toString() {
			return "IssuedToken[value=<hidden>, expiresInSeconds=%d]".formatted(expiresInSeconds);
		}

	}

}
