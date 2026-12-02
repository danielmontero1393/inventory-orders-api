package com.danielmontero.inventory.product;

import com.danielmontero.inventory.common.ConflictException;

public class InsufficientStockException extends ConflictException {

	public InsufficientStockException(String sku, int requested, int available) {
		super("Insufficient stock for product %s: requested %d, available %d".formatted(sku, requested, available));
	}

}
