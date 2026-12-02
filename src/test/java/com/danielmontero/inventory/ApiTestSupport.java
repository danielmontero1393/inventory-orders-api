package com.danielmontero.inventory;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

/**
 * Base class for API tests: starts the whole application against a PostgreSQL container
 * and sends real HTTP-style requests through MockMvc.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public abstract class ApiTestSupport {

	@Autowired
	protected MockMvc mvc;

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

}
