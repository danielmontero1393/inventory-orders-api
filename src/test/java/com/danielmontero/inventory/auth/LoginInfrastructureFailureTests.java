package com.danielmontero.inventory.auth;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.danielmontero.inventory.ApiTestSupport;

/**
 * When sign-in fails because something is broken (for example the database is unreachable),
 * the caller must get a server error, not "wrong password" or "not authenticated".
 */
class LoginInfrastructureFailureTests extends ApiTestSupport {

	@MockitoBean
	private AuthenticationManager authenticationManager;

	@Test
	void anInfrastructureFailureIsAServerErrorAndLeaksNoDetails() throws Exception {
		given(authenticationManager.authenticate(any()))
			.willThrow(new InternalAuthenticationServiceException("connection to db-internal-host:5432 refused"));

		anonymous.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
				{"email": "someone@example.com", "password": "correct-horse-battery"}
				"""))
			.andExpect(status().isInternalServerError())
			.andExpect(content().string(not(containsString("db-internal-host"))));
	}

}
