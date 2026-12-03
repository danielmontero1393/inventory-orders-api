package com.danielmontero.inventory.security;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.danielmontero.inventory.ApiTestSupport;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

/**
 * Forged, altered, and expired tokens must all be rejected.
 */
class TokenValidationTests extends ApiTestSupport {

	private static final String ISSUER = "inventory-orders-api";

	/** The application's own encoder, so tokens here are signed with the real key. */
	@Autowired
	private JwtEncoder realEncoder;

	@Test
	void acceptsAValidToken() throws Exception {
		expectStatus(sign(realEncoder, claims(ISSUER, Instant.now(), Instant.now().plusSeconds(300))), 200);
	}

	@Test
	void rejectsAnExpiredToken() throws Exception {
		Instant longAgo = Instant.now().minusSeconds(3600);
		expectStatus(sign(realEncoder, claims(ISSUER, longAgo, longAgo.plusSeconds(300))), 401);
	}

	@Test
	void rejectsATokenFromAnotherIssuer() throws Exception {
		expectStatus(sign(realEncoder, claims("someone-else", Instant.now(), Instant.now().plusSeconds(300))), 401);
	}

	@Test
	void rejectsATokenSignedWithAnotherKey() throws Exception {
		byte[] otherKey = "a-completely-different-32-byte-k!".getBytes(StandardCharsets.UTF_8);
		JwtEncoder attacker = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(otherKey, "HmacSHA256")));

		expectStatus(sign(attacker, claims(ISSUER, Instant.now(), Instant.now().plusSeconds(300))), 401);
	}

	@Test
	void rejectsATokenWhoseContentWasAltered() throws Exception {
		String[] parts = login(createUser("correct-horse-battery"), "correct-horse-battery").split("\\.");

		// Rewrite the payload to claim the ADMIN role, keeping the original signature.
		String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
		String forged = base64Url(payload.replace("\"USER\"", "\"ADMIN\""));

		expectStatus(parts[0] + "." + forged + "." + parts[2], 401);
	}

	@Test
	void rejectsAnUnsignedToken() throws Exception {
		// The "none" algorithm means "trust me, no signature": a classic JWT attack.
		String header = base64Url("{\"alg\":\"none\",\"typ\":\"JWT\"}");
		String payload = base64Url("{\"iss\":\"%s\",\"sub\":\"%s\",\"roles\":[\"ADMIN\"],\"exp\":%d}".formatted(ISSUER,
				ADMIN_EMAIL, Instant.now().plusSeconds(300).getEpochSecond()));

		expectStatus(header + "." + payload + ".", 401);
	}

	@Test
	void rejectsATokenSignedWithAnotherAlgorithm() throws Exception {
		// Signed with the real key, but with HS512 instead of HS256. Only HS256 is accepted.
		String header = base64Url("{\"alg\":\"HS512\",\"typ\":\"JWT\"}");
		String payload = base64Url("{\"iss\":\"%s\",\"sub\":\"%s\",\"roles\":[\"ADMIN\"],\"exp\":%d}".formatted(ISSUER,
				ADMIN_EMAIL, Instant.now().plusSeconds(300).getEpochSecond()));
		Mac mac = Mac.getInstance("HmacSHA512");
		mac.init(new SecretKeySpec(Base64.getDecoder().decode(TEST_JWT_SECRET), "HmacSHA512"));
		String signature = Base64.getUrlEncoder()
			.withoutPadding()
			.encodeToString(mac.doFinal((header + "." + payload).getBytes(StandardCharsets.UTF_8)));

		expectStatus(header + "." + payload + "." + signature, 401);
	}

	@Test
	void rejectsACorrectlySignedTokenThatNeverExpires() throws Exception {
		JwtClaimsSet noExpiry = JwtClaimsSet.builder()
			.issuer(ISSUER)
			.subject(ADMIN_EMAIL)
			.issuedAt(Instant.now())
			.claim("roles", List.of("ADMIN"))
			.build();

		expectStatus(sign(realEncoder, noExpiry), 401);
	}

	@Test
	void aValidTokenWithoutRolesCanDoNothing() throws Exception {
		JwtClaimsSet noRoles = JwtClaimsSet.builder()
			.issuer(ISSUER)
			.subject(ADMIN_EMAIL)
			.issuedAt(Instant.now())
			.expiresAt(Instant.now().plusSeconds(300))
			.claim("roles", List.of())
			.build();

		expectStatus(sign(realEncoder, noRoles), 403);
	}

	@Test
	void rejectsGarbageAndOtherSchemes() throws Exception {
		expectStatus("not-a-token", 401);
		anonymous.perform(get("/api/v1/products").header(HttpHeaders.AUTHORIZATION, "Basic YWRtaW46YWRtaW4="))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void aRejectedTokenGetsNoExplanation() throws Exception {
		Instant longAgo = Instant.now().minusSeconds(3600);
		String expired = sign(realEncoder, claims(ISSUER, longAgo, longAgo.plusSeconds(300)));

		// The response says the token is invalid, but not that it expired or when.
		anonymous.perform(get("/api/v1/products").header(HttpHeaders.AUTHORIZATION, bearer(expired)))
			.andExpect(status().isUnauthorized())
			.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer error=\"invalid_token\""))
			.andExpect(content().string(not(containsString("expired"))));
	}

	private void expectStatus(String token, int expected) throws Exception {
		anonymous.perform(get("/api/v1/products").header(HttpHeaders.AUTHORIZATION, bearer(token)))
			.andExpect(status().is(expected));
	}

	private static JwtClaimsSet claims(String issuer, Instant issuedAt, Instant expiresAt) {
		return JwtClaimsSet.builder()
			.issuer(issuer)
			.subject(ADMIN_EMAIL)
			.issuedAt(issuedAt)
			.expiresAt(expiresAt)
			.claim("roles", List.of("ADMIN"))
			.build();
	}

	private static String sign(JwtEncoder encoder, JwtClaimsSet claims) {
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

	private static String base64Url(String text) {
		return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
	}

}
