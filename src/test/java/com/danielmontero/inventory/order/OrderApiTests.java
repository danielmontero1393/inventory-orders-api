package com.danielmontero.inventory.order;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import com.danielmontero.inventory.ApiTestSupport;

class OrderApiTests extends ApiTestSupport {

	@Test
	void createsAnOrderAndTakesItemsOutOfStock() throws Exception {
		long customerId = createCustomer();
		long keyboard = createProduct("100.00", 10);
		long mouse = createProduct("25.50", 5);

		long orderId = idOf(placeOrder(customerId, keyboard, 2, mouse, 1)
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("PENDING"))
			.andExpect(jsonPath("$.totalAmount").value(225.50))
			.andExpect(jsonPath("$.items", hasSize(2)))
			.andExpect(jsonPath("$.items[0].unitPrice").value(100.00))
			.andExpect(jsonPath("$.items[0].subtotal").value(200.00)));

		expectStock(keyboard, 8);
		expectStock(mouse, 4);

		mvc.perform(get("/api/v1/orders/{id}", orderId))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.customerId").value(customerId))
			.andExpect(jsonPath("$.items", hasSize(2)));

		mvc.perform(get("/api/v1/customers/{id}/orders", customerId))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.totalElements").value(1))
			.andExpect(jsonPath("$.content[0].id").value(orderId));
	}

	@Test
	void rejectsAnOrderWithoutEnoughStockAndSavesNothing() throws Exception {
		long customerId = createCustomer();
		long inStock = createProduct("10.00", 5);
		long scarce = createProduct("10.00", 1);

		// The first line is valid, the second is not: the whole order must be rolled back.
		placeOrder(customerId, inStock, 2, scarce, 3)
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value(containsString("Insufficient stock")));

		expectStock(inStock, 5);
		expectStock(scarce, 1);
		mvc.perform(get("/api/v1/customers/{id}/orders", customerId))
			.andExpect(jsonPath("$.totalElements").value(0));
	}

	@Test
	void cancellingAnOrderReturnsItsItemsToStock() throws Exception {
		long customerId = createCustomer();
		long product = createProduct("10.00", 5);
		long orderId = idOf(placeOrder(customerId, product, 3).andExpect(status().isCreated()));
		expectStock(product, 2);

		changeStatus(orderId, "CANCELLED").andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("CANCELLED"));
		expectStock(product, 5);

		// A cancelled order is final.
		changeStatus(orderId, "CONFIRMED").andExpect(status().isConflict());
		expectStock(product, 5);
	}

	@Test
	void ordersFollowTheStatusFlow() throws Exception {
		long orderId = idOf(placeOrder(createCustomer(), createProduct("10.00", 5), 1));

		// Cannot ship an order that was never confirmed.
		changeStatus(orderId, "SHIPPED").andExpect(status().isConflict());

		changeStatus(orderId, "CONFIRMED").andExpect(status().isOk());
		changeStatus(orderId, "SHIPPED").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SHIPPED"));

		// A shipped order cannot be cancelled.
		changeStatus(orderId, "CANCELLED").andExpect(status().isConflict());

		mvc.perform(get("/api/v1/orders").param("status", "SHIPPED"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.content[?(@.id == %d)]".formatted(orderId)).exists());
	}

	@Test
	void rejectsInvalidOrders() throws Exception {
		long product = createProduct("10.00", 5);

		// Unknown customer.
		placeOrder(999_999, product, 1).andExpect(status().isNotFound());

		// No items.
		postJson("/api/v1/orders", """
				{"customerId": %d, "items": []}
				""".formatted(createCustomer()))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors.items").exists());

		// Quantity must be at least 1.
		placeOrder(createCustomer(), product, 0).andExpect(status().isBadRequest());

		// Unknown status value.
		long orderId = idOf(placeOrder(createCustomer(), product, 1));
		changeStatus(orderId, "LOST").andExpect(status().isBadRequest());
	}

	@Test
	void cannotDeleteAProductOrCustomerThatHasOrders() throws Exception {
		long customerId = createCustomer();
		long product = createProduct("10.00", 5);
		placeOrder(customerId, product, 1).andExpect(status().isCreated());

		mvc.perform(delete("/api/v1/products/{id}", product)).andExpect(status().isConflict());
		mvc.perform(delete("/api/v1/customers/{id}", customerId)).andExpect(status().isConflict());

		// Both are still there.
		mvc.perform(get("/api/v1/products/{id}", product)).andExpect(status().isOk());
		mvc.perform(get("/api/v1/customers/{id}", customerId)).andExpect(status().isOk());
	}

	private ResultActions placeOrder(long customerId, long productId, int quantity) throws Exception {
		return postJson("/api/v1/orders", """
				{"customerId": %d, "items": [{"productId": %d, "quantity": %d}]}
				""".formatted(customerId, productId, quantity));
	}

	private ResultActions placeOrder(long customerId, long firstProduct, int firstQuantity, long secondProduct,
			int secondQuantity) throws Exception {
		return postJson("/api/v1/orders", """
				{"customerId": %d, "items": [
					{"productId": %d, "quantity": %d},
					{"productId": %d, "quantity": %d}
				]}
				""".formatted(customerId, firstProduct, firstQuantity, secondProduct, secondQuantity));
	}

	private ResultActions changeStatus(long orderId, String status) throws Exception {
		return mvc.perform(patch("/api/v1/orders/{id}/status", orderId).contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"status": "%s"}
					""".formatted(status)));
	}

	private void expectStock(long productId, int expected) throws Exception {
		mvc.perform(get("/api/v1/products/{id}", productId))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.stockQuantity").value(expected));
	}

}
