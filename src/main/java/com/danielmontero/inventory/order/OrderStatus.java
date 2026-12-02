package com.danielmontero.inventory.order;

public enum OrderStatus {

	PENDING,
	CONFIRMED,
	SHIPPED,
	CANCELLED;

	/**
	 * Allowed moves: PENDING -> CONFIRMED -> SHIPPED, and PENDING or CONFIRMED -> CANCELLED.
	 * SHIPPED and CANCELLED are final.
	 */
	public boolean canTransitionTo(OrderStatus target) {
		return switch (this) {
			case PENDING -> target == CONFIRMED || target == CANCELLED;
			case CONFIRMED -> target == SHIPPED || target == CANCELLED;
			case SHIPPED, CANCELLED -> false;
		};
	}

}
