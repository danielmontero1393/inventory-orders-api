package com.danielmontero.inventory.order;

import java.net.URI;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.danielmontero.inventory.common.PageResponse;

import org.springdoc.core.annotations.ParameterObject;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@Tag(name = "Orders", description = "Orders and their status flow")
@RequestMapping("/api/v1/orders")
public class OrderController {

	private final OrderService service;

	public OrderController(OrderService service) {
		this.service = service;
	}

	// Example: GET /api/v1/orders?status=PENDING&page=0&size=20
	@Operation(summary = "List orders, optionally filtered by status")
	@GetMapping
	public PageResponse<OrderSummaryResponse> list(@RequestParam(required = false) OrderStatus status,
			@ParameterObject @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
		return PageResponse.from(service.findAll(status, pageable));
	}

	@Operation(summary = "Get an order with its items")
	@GetMapping("/{id}")
	public OrderResponse get(@PathVariable Long id) {
		return service.findById(id);
	}

	@Operation(summary = "Create an order and take its items out of stock")
	@ApiResponse(responseCode = "201", description = "Created")
	@PostMapping
	public ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
		OrderResponse created = service.create(request);
		return ResponseEntity.created(URI.create("/api/v1/orders/" + created.id())).body(created);
	}

	// Orders are never edited or deleted; they only move through their status flow.
	@Operation(summary = "Change the status of an order")
	@PatchMapping("/{id}/status")
	public OrderResponse updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateOrderStatusRequest request) {
		return service.updateStatus(id, request.status());
	}

}
