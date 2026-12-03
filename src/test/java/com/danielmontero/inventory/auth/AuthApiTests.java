package com.danielmontero.inventory.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import com.danielmontero.inventory.ApiTestSupport;

class AuthApiTests extends ApiTestSupport {

	private static final String PASSWORD = "correct-horse-battery";

	@Test
	void signsInAndReturnsAUsableToken() throws Exception {
		String email = createUser(PASSWORD);

		String token = login(email, PASSWORD);

		anonymous.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value(email))
			.andExpect(jsonPath("$.roles", contains("USER")));
	}

	@Test
	void loginResponseDescribesTheToken() throws Exception {
		String email = createUser(PASSWORD);

		attemptLogin(email, PASSWORD).andExpect(status().isOk())
			.andExpect(jsonPath("$.tokenType").value("Bearer"))
			.andExpect(jsonPath("$.expiresIn", greaterThan(0)))
			.andExpect(jsonPath("$.accessToken").isNotEmpty())
			// Tokens must not be stored by browsers or proxies.
			.andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")));
	}

	@Test
	void failedLoginsLookTheSameForUnknownEmailAndWrongPassword() throws Exception {
		String email = createUser(PASSWORD);

		String wrongPassword = attemptLogin(email, "wrong-password-123").andExpect(status().isUnauthorized())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andReturn()
			.getResponse()
			.getContentAsString();
		String unknownEmail = attemptLogin(unique("ghost") + "@example.com", PASSWORD)
			.andExpect(status().isUnauthorized())
			.andReturn()
			.getResponse()
			.getContentAsString();

		// Identical bodies: an attacker cannot use the response to learn which emails are registered.
		assertThat(wrongPassword).isEqualTo(unknownEmail).contains("Invalid email or password");
	}

	@Test
	void aPasswordLongerThanBcryptAllowsIsAWrongPasswordNotAServerError() throws Exception {
		// 30 characters, 90 bytes: passes the character limit but exceeds bcrypt's 72 bytes.
		String oversized = "€".repeat(30);

		attemptLogin(createUser(PASSWORD), oversized).andExpect(status().isUnauthorized());
		attemptLogin(unique("ghost") + "@example.com", oversized).andExpect(status().isUnauthorized());
	}

	@Test
	void rejectsMalformedLoginRequests() throws Exception {
		attemptLogin("", "").andExpect(status().isBadRequest());
		attemptLogin("someone@example.com", "x".repeat(500)).andExpect(status().isBadRequest());
	}

	@Test
	void signingInWorksEvenWhenAStaleTokenIsAttached() throws Exception {
		String email = createUser(PASSWORD);

		// A client that still sends an old, invalid token must be able to sign in again.
		anonymous.perform(post("/api/v1/auth/login").header(HttpHeaders.AUTHORIZATION, "Bearer stale.or.garbage")
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"email": "%s", "password": "%s"}
					""".formatted(email, PASSWORD))).andExpect(status().isOk());
	}

	@Test
	void theBootstrapAdministratorCanSignIn() throws Exception {
		String token = login(ADMIN_EMAIL, ADMIN_PASSWORD);

		anonymous.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.roles", contains("ADMIN")));
	}

	@Test
	void thereIsNoPublicSignUp() throws Exception {
		anonymous.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
				{"email": "intruder@example.com", "password": "%s", "role": "ADMIN"}
				""".formatted(PASSWORD))).andExpect(status().isUnauthorized());
	}

	private ResultActions attemptLogin(String email, String password) throws Exception {
		return anonymous.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
				{"email": "%s", "password": "%s"}
				""".formatted(email, password)));
	}

}
