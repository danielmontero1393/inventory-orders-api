package com.danielmontero.inventory;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

class OpenApiDocsTests extends ApiTestSupport {

	@Test
	void servesTheOpenApiSpecification() throws Exception {
		anonymous.perform(get("/v3/api-docs"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.info.title").value("Inventory & Orders API"))
			.andExpect(jsonPath("$.paths['/api/v1/products']").exists())
			.andExpect(jsonPath("$.paths['/api/v1/orders/{id}/status']").exists());
	}

	@Test
	void servesSwaggerUi() throws Exception {
		anonymous.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
	}

}
