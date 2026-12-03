package com.danielmontero.inventory.product;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import com.danielmontero.inventory.ApiTestSupport;

class ProductApiTests extends ApiTestSupport {

	@Test
	void createsReadsUpdatesAndDeletesAProduct() throws Exception {
		String sku = unique("SKU");

		ResultActions created = postJson("/api/v1/products", """
				{"sku": "%s", "name": "Desk lamp", "description": "LED lamp", "price": 39.90, "stockQuantity": 10}
				""".formatted(sku))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.sku").value(sku))
			.andExpect(jsonPath("$.price").value(39.90))
			.andExpect(jsonPath("$.createdAt").isNotEmpty());
		long id = idOf(created);
		created.andExpect(header().string("Location", "/api/v1/products/" + id));

		mvc.perform(get("/api/v1/products/{id}", id))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.name").value("Desk lamp"));

		mvc.perform(put("/api/v1/products/{id}", id).contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "Desk lamp v2", "description": null, "price": 45.00, "stockQuantity": 7}
				"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.name").value("Desk lamp v2"))
			.andExpect(jsonPath("$.stockQuantity").value(7))
			.andExpect(jsonPath("$.sku").value(sku));

		mvc.perform(delete("/api/v1/products/{id}", id)).andExpect(status().isNoContent());

		mvc.perform(get("/api/v1/products/{id}", id))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.title").value("Resource not found"));
	}

	@Test
	void listsProductsInPages() throws Exception {
		// The seed migration adds five products.
		mvc.perform(get("/api/v1/products").param("size", "2").param("sort", "id,asc"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.content", hasSize(2)))
			.andExpect(jsonPath("$.size").value(2))
			.andExpect(jsonPath("$.page").value(0))
			.andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(5)));
	}

	@Test
	void capsThePageSize() throws Exception {
		mvc.perform(get("/api/v1/products").param("size", "100000"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.size").value(100));
	}

	@Test
	void rejectsAnInvalidProduct() throws Exception {
		postJson("/api/v1/products", """
				{"sku": "", "name": "No price", "price": -1, "stockQuantity": 5}
				""")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.title").value("Validation failed"))
			.andExpect(jsonPath("$.errors.sku").exists())
			.andExpect(jsonPath("$.errors.price").exists());
	}

	@Test
	void rejectsADuplicateSku() throws Exception {
		String body = """
				{"sku": "%s", "name": "Original", "price": 10.00, "stockQuantity": 1}
				""".formatted(unique("SKU"));

		postJson("/api/v1/products", body).andExpect(status().isCreated());
		postJson("/api/v1/products", body).andExpect(status().isConflict());
	}

	@Test
	void rejectsSortingByAnUnknownField() throws Exception {
		mvc.perform(get("/api/v1/products").param("sort", "doesNotExist,asc")).andExpect(status().isBadRequest());
	}

}
