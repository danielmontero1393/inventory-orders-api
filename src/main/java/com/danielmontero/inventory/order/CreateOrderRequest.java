package com.danielmontero.inventory.order;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record CreateOrderRequest(
		@NotNull Long customerId,
		@NotEmpty @Valid List<Item> items) {

	public record Item(
			@NotNull Long productId,
			@NotNull @Min(1) Integer quantity) {
	}

}
