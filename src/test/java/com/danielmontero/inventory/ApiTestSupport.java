package com.danielmontero.inventory;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.jayway.jsonpath.JsonPath;

/**
 * Base class for API tests: starts the whole application against a PostgreSQL container
 * and sends real HTTP-style requests through MockMvc.
 *
 * Two clients are available:
 * "mvc" is already signed in as an administrator, for tests about business behavior;
 * "anonymous" sends no credentials, for tests about security itself.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {
		// Test-only values. Real deployments get these from environment variables.
		"app.security.jwt.secret=" + ApiTestSupport.TEST_JWT_SECRET,
		"app.security.admin.email=" + ApiTestSupport.ADMIN_EMAIL,
		"app.security.admin.password=" + ApiTestSupport.ADMIN_PASSWORD })
public abstract class ApiTestSupport {

	/** Base64 of a fixed 32-byte key, used only by tests. */
	protected static final String TEST_JWT_SECRET = "dGVzdC1vbmx5LXNpZ25pbmcta2V5LTMyLWJ5dGVzISE=";

	protected static final String ADMIN_EMAIL = "admin@test.example";

	protected static final String ADMIN_PASSWORD = "test-only-admin-password";

	@Autowired
	private WebApplicationContext context;

	/** Sends requests without credentials. */
	@Autowired
	protected MockMvc anonymous;

	/** Sends every request as a signed-in administrator. */
	protected MockMvc mvc;

	@BeforeEach
	void signInAsAdministrator() {
		this.mvc = MockMvcBuilders.webAppContextSetup(context)
			.defaultRequest(get("/").with(jwt().jwt(token -> token.subject(ADMIN_EMAIL))
				.authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
			.apply(springSecurity())
			.build();
	}

	protected ResultActions postJson(String url, String json) throws Exception {
		return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	/** Reads the "id" field from a JSON response. */
	protected static long idOf(ResultActions result) throws Exception {
		Number id = JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
		return id.longValue();
	}

	/** Tests share one database, so each one creates its own data with unique values. */
	protected static String unique(String prefix) {
		return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
	}

	protected long createProduct(String price, int stock) throws Exception {
		return idOf(postJson("/api/v1/products", """
				{"sku": "%s", "name": "Test product", "price": %s, "stockQuantity": %d}
				""".formatted(unique("SKU"), price, stock)));
	}

	protected long createCustomer() throws Exception {
		return idOf(postJson("/api/v1/customers", """
				{"name": "Test customer", "email": "%s@example.com"}
				""".formatted(unique("customer"))));
	}

	// ----- Real accounts and real sign-in, for security tests -----

	/** Creates a USER account (as the administrator) and returns its email. */
	protected String createUser(String password) throws Exception {
		String email = unique("user") + "@example.com";
		postJson("/api/v1/users", """
				{"email": "%s", "password": "%s", "role": "USER"}
				""".formatted(email, password)).andExpect(status().isCreated());
		return email;
	}

	/** Signs in through the real login endpoint and returns the access token. */
	protected String login(String email, String password) throws Exception {
		String body = anonymous.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
				{"email": "%s", "password": "%s"}
				""".formatted(email, password)))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString();
		return JsonPath.read(body, "$.accessToken");
	}

	protected static String bearer(String token) {
		return "Bearer " + token;
	}

}
