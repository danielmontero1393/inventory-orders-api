package com.danielmontero.inventory.order;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.danielmontero.inventory.common.PageResponse;

/**
 * Orders of one customer. It lives in the order package so that "customer" does not depend on "order".
 */
import org.springdoc.core.annotations.ParameterObject;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Orders", description = "Orders and their status flow")
public class CustomerOrderController {

	private final OrderService service;

	public CustomerOrderController(OrderService service) {
		this.service = service;
	}

	@Operation(summary = "List a customer's orders")
	@GetMapping("/api/v1/customers/{customerId}/orders")
	public PageResponse<OrderSummaryResponse> list(@PathVariable Long customerId,
			@ParameterObject @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
		return PageResponse.from(service.findByCustomer(customerId, pageable));
	}

}
