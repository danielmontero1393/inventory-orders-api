package com.danielmontero.inventory.customer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.danielmontero.inventory.ApiTestSupport;

class CustomerApiTests extends ApiTestSupport {

	@Test
	void createsReadsAndUpdatesACustomer() throws Exception {
		String email = unique("buyer") + "@example.com";

		long id = idOf(postJson("/api/v1/customers", """
				{"name": "Globex", "email": "%s"}
				""".formatted(email))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.email").value(email)));

		mvc.perform(put("/api/v1/customers/{id}", id).contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "Globex Corporation", "email": "%s"}
				""".formatted(email)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.name").value("Globex Corporation"));

		mvc.perform(get("/api/v1/customers/{id}", id))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.name").value("Globex Corporation"));
	}

	@Test
	void rejectsAnInvalidEmail() throws Exception {
		postJson("/api/v1/customers", """
				{"name": "Bad email", "email": "not-an-email"}
				""")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.email").exists());
	}

	@Test
	void rejectsADuplicateEmail() throws Exception {
		String body = """
				{"name": "Initech", "email": "%s@example.com"}
				""".formatted(unique("initech"));

		postJson("/api/v1/customers", body).andExpect(status().isCreated());
		postJson("/api/v1/customers", body).andExpect(status().isConflict());
	}

	@Test
	void returnsNotFoundForAnUnknownCustomer() throws Exception {
		mvc.perform(get("/api/v1/customers/{id}", 999_999)).andExpect(status().isNotFound());
	}

}
