package com.danielmontero.inventory.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.danielmontero.inventory.ApiTestSupport;
import com.jayway.jsonpath.JsonPath;

/**
 * Who can call what, checked with real tokens obtained from the login endpoint.
 */
class AccessRulesTests extends ApiTestSupport {

	private static final String PASSWORD = "correct-horse-battery";

	private static final String PRODUCT_JSON = """
			{"sku": "%s", "name": "Guarded product", "price": 10.00, "stockQuantity": 5}
			""";

	private static final String USER_JSON = """
			{"email": "intruder@example.com", "password": "correct-horse-battery", "role": "ADMIN"}
			""";

	@Test
	void publicEndpointsNeedNoToken() throws Exception {
		anonymous.perform(get("/actuator/health")).andExpect(status().isOk());
		anonymous.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
		anonymous.perform(get("/v3/api-docs")).andExpect(status().isOk());
		anonymous.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
	}

	@Test
	void publicEndpointsIgnoreAnInvalidToken() throws Exception {
		// A stale token attached by habit must not turn a public endpoint into a 401.
		anonymous.perform(get("/actuator/health").header(HttpHeaders.AUTHORIZATION, "Bearer stale.or.garbage"))
			.andExpect(status().isOk());
	}

	@Test
	void everyApiEndpointRejectsRequestsWithoutAToken() throws Exception {
		MockHttpServletRequestBuilder[] requests = { get("/api/v1/products"), get("/api/v1/products/1"),
				head("/api/v1/products"), get("/api/v1/customers"), get("/api/v1/customers/1"),
				get("/api/v1/customers/1/orders"), get("/api/v1/orders"), get("/api/v1/orders/1"),
				get("/api/v1/auth/me"), get("/api/v1/users"), json(post("/api/v1/users"), USER_JSON),
				json(post("/api/v1/products"), "{}"), json(put("/api/v1/products/1"), "{}"),
				delete("/api/v1/products/1"), json(post("/api/v1/customers"), "{}"),
				json(put("/api/v1/customers/1"), "{}"), delete("/api/v1/customers/1"),
				json(post("/api/v1/orders"), "{}"), json(patch("/api/v1/orders/1/status"), "{}") };

		for (MockHttpServletRequestBuilder request : requests) {
			anonymous.perform(request)
				.andExpect(status().isUnauthorized())
				.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"));
		}

		// The error body uses the API's standard format.
		anonymous.perform(get("/api/v1/products"))
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.status").value(401));
	}

	@Test
	void aUserCanReadAndCreateOrdersButNotChangeAnythingElse() throws Exception {
		long product = createProduct("10.00", 5);
		long customer = createCustomer();
		String user = bearer(login(createUser(PASSWORD), PASSWORD));

		// Allowed: reading.
		anonymous.perform(get("/api/v1/products").header(HttpHeaders.AUTHORIZATION, user)).andExpect(status().isOk());
		anonymous.perform(head("/api/v1/products").header(HttpHeaders.AUTHORIZATION, user)).andExpect(status().isOk());
		anonymous.perform(get("/api/v1/customers/{id}", customer).header(HttpHeaders.AUTHORIZATION, user))
			.andExpect(status().isOk());

		// Allowed: creating an order.
		String order = anonymous
			.perform(json(post("/api/v1/orders"), """
					{"customerId": %d, "items": [{"productId": %d, "quantity": 1}]}
					""".formatted(customer, product)).header(HttpHeaders.AUTHORIZATION, user))
			.andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getContentAsString();
		Number orderId = JsonPath.read(order, "$.id");

		// Forbidden: changing products, customers, or an order's status, and anything about accounts.
		MockHttpServletRequestBuilder[] forbidden = {
				json(post("/api/v1/products"), PRODUCT_JSON.formatted(unique("SKU"))),
				json(put("/api/v1/products/" + product), """
						{"name": "Hacked", "price": 0.01, "stockQuantity": 999}
						"""),
				delete("/api/v1/products/" + product),
				json(post("/api/v1/customers"), """
						{"name": "Nope", "email": "nope@example.com"}
						"""),
				json(put("/api/v1/customers/" + customer), """
						{"name": "Nope", "email": "nope@example.com"}
						"""),
				delete("/api/v1/customers/" + customer),
				json(patch("/api/v1/orders/" + orderId + "/status"), """
						{"status": "CONFIRMED"}
						"""),
				get("/api/v1/users"),
				json(post("/api/v1/users"), USER_JSON) };

		for (MockHttpServletRequestBuilder request : forbidden) {
			anonymous.perform(request.header(HttpHeaders.AUTHORIZATION, user))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(403));
		}

		// Nothing was changed by the forbidden requests.
		mvc.perform(get("/api/v1/products/{id}", product))
			.andExpect(jsonPath("$.name").value("Test product"))
			.andExpect(jsonPath("$.stockQuantity").value(4));
		mvc.perform(get("/api/v1/orders/{id}", orderId.longValue())).andExpect(jsonPath("$.status").value("PENDING"));
	}

	@Test
	void aUserCannotMakeThemselvesAnAdministrator() throws Exception {
		String email = createUser(PASSWORD);
		String user = bearer(login(email, PASSWORD));

		anonymous.perform(json(post("/api/v1/users"), """
				{"email": "%s", "password": "%s", "role": "ADMIN"}
				""".formatted(unique("escalate") + "@example.com", PASSWORD)).header(HttpHeaders.AUTHORIZATION, user))
			.andExpect(status().isForbidden());

		// Signing in again still yields a plain USER.
		anonymous.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(login(email, PASSWORD))))
			.andExpect(jsonPath("$.roles[0]").value("USER"))
			.andExpect(jsonPath("$.roles.length()").value(1));
	}

	@Test
	void anAdministratorCanChangeTheCatalogAndManageAccounts() throws Exception {
		String admin = bearer(login(ADMIN_EMAIL, ADMIN_PASSWORD));

		anonymous
			.perform(json(post("/api/v1/products"), PRODUCT_JSON.formatted(unique("SKU")))
				.header(HttpHeaders.AUTHORIZATION, admin))
			.andExpect(status().isCreated());
		anonymous.perform(get("/api/v1/users").header(HttpHeaders.AUTHORIZATION, admin)).andExpect(status().isOk());
	}

	@Test
	void pathsOutsideTheApiAreDeniedByDefault() throws Exception {
		String user = bearer(login(createUser(PASSWORD), PASSWORD));

		// Other actuator endpoints are not public, even for signed-in accounts.
		anonymous.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
		anonymous.perform(get("/actuator/env").header(HttpHeaders.AUTHORIZATION, user))
			.andExpect(status().isForbidden());
	}

	private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
		return request.contentType(MediaType.APPLICATION_JSON).content(body);
	}

}
