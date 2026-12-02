package com.danielmontero.inventory.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** An order with its items, used when reading a single order. */
public record OrderResponse(Long id, Long customerId, String customerName, OrderStatus status,
		BigDecimal totalAmount, Instant createdAt, List<Item> items) {

	public record Item(Long productId, String sku, String productName, int quantity, BigDecimal unitPrice,
			BigDecimal subtotal) {

		static Item from(OrderItem item) {
			return new Item(item.getProduct().getId(), item.getProduct().getSku(), item.getProduct().getName(),
					item.getQuantity(), item.getUnitPrice(), item.getSubtotal());
		}

	}

	static OrderResponse from(Order order) {
		return new OrderResponse(order.getId(), order.getCustomer().getId(), order.getCustomer().getName(),
				order.getStatus(), order.getTotalAmount(), order.getCreatedAt(),
				order.getItems().stream().map(Item::from).toList());
	}

}
