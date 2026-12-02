package com.danielmontero.inventory.order;

import java.math.BigDecimal;
import java.time.Instant;

/** An order without its items, used in lists. */
public record OrderSummaryResponse(Long id, Long customerId, String customerName, OrderStatus status,
		BigDecimal totalAmount, Instant createdAt) {

	static OrderSummaryResponse from(Order order) {
		return new OrderSummaryResponse(order.getId(), order.getCustomer().getId(), order.getCustomer().getName(),
				order.getStatus(), order.getTotalAmount(), order.getCreatedAt());
	}

}
