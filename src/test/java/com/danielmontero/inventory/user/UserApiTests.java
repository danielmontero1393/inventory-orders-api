package com.danielmontero.inventory.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;

import com.danielmontero.inventory.ApiTestSupport;

/**
 * Account creation by an administrator. Who may call these endpoints is covered in AccessRulesTests.
 */
class UserApiTests extends ApiTestSupport {

	private static final String PASSWORD = "correct-horse-battery";

	@Autowired
	private UserRepository users;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Test
	void createsAnAccountWithoutExposingThePassword() throws Exception {
		String email = unique("new") + "@example.com";

		String body = create(email, PASSWORD, "USER").andExpect(status().isCreated())
			.andExpect(jsonPath("$.email").value(email))
			.andExpect(jsonPath("$.role").value("USER"))
			.andExpect(jsonPath("$.password").doesNotExist())
			.andExpect(jsonPath("$.passwordHash").doesNotExist())
			.andReturn()
			.getResponse()
			.getContentAsString();
		assertThat(body).doesNotContain(PASSWORD);

		// The database holds a bcrypt hash, never the password itself.
		UserAccount stored = users.findByEmail(email).orElseThrow();
		assertThat(stored.getPasswordHash()).startsWith("{bcrypt}").doesNotContain(PASSWORD);
		assertThat(passwordEncoder.matches(PASSWORD, stored.getPasswordHash())).isTrue();
	}

	@Test
	void anAdministratorCanCreateAnotherAdministrator() throws Exception {
		String email = unique("boss") + "@example.com";

		create(email, PASSWORD, "ADMIN").andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("ADMIN"));

		assertThat(users.findByEmail(email).map(UserAccount::getRole)).contains(Role.ADMIN);
	}

	@Test
	void treatsEmailsAsCaseInsensitive() throws Exception {
		String email = unique("case") + "@example.com";
		create(email.toUpperCase(), PASSWORD, "USER").andExpect(status().isCreated())
			.andExpect(jsonPath("$.email").value(email));

		// The same address in another case is the same account.
		create(email, PASSWORD, "USER").andExpect(status().isConflict());
		assertThat(login("  " + email.toUpperCase() + " ", PASSWORD)).isNotBlank();
	}

	@Test
	void rejectsInvalidAccounts() throws Exception {
		// Password too short.
		create(unique("a") + "@example.com", "short", "USER").andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.password").exists());

		// Not an email.
		create("not-an-email", PASSWORD, "USER").andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.email").exists());

		// Unknown role.
		create(unique("b") + "@example.com", PASSWORD, "SUPERUSER").andExpect(status().isBadRequest());

		// Missing role.
		postJson("/api/v1/users", """
				{"email": "%s@example.com", "password": "%s"}
				""".formatted(unique("c"), PASSWORD)).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.role").exists());

		// 30 characters but 90 bytes: over bcrypt's limit, so it must be rejected rather than cut.
		String email = unique("long") + "@example.com";
		create(email, "€".repeat(30), "USER").andExpect(status().isBadRequest());
		assertThat(users.existsByEmail(email)).isFalse();
	}

	@Test
	void validationErrorsNeverEchoThePassword() throws Exception {
		create("not-an-email", "short-pw", "USER").andExpect(status().isBadRequest())
			.andExpect(content().string(not(containsString("short-pw"))));
	}

	@Test
	void listsAccountsWithoutPasswordHashes() throws Exception {
		createUser(PASSWORD);

		mvc.perform(get("/api/v1/users"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.content").isNotEmpty())
			.andExpect(content().string(not(containsString("bcrypt"))))
			.andExpect(content().string(not(containsString("passwordHash"))));
	}

	private ResultActions create(String email, String password, String role) throws Exception {
		return postJson("/api/v1/users", """
				{"email": "%s", "password": "%s", "role": "%s"}
				""".formatted(email, password, role));
	}

}
