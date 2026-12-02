package com.danielmontero.inventory.product;

import java.net.URI;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.danielmontero.inventory.common.PageResponse;

import org.springdoc.core.annotations.ParameterObject;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@Tag(name = "Products", description = "Product catalog and stock")
@RequestMapping("/api/v1/products")
public class ProductController {

	private final ProductService service;

	public ProductController(ProductService service) {
		this.service = service;
	}

	// Example: GET /api/v1/products?page=0&size=20&sort=name,asc
	@Operation(summary = "List products")
	@GetMapping
	public PageResponse<ProductResponse> list(@ParameterObject @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
		return PageResponse.from(service.findAll(pageable));
	}

	@Operation(summary = "Get a product by id")
	@GetMapping("/{id}")
	public ProductResponse get(@PathVariable Long id) {
		return service.findById(id);
	}

	@Operation(summary = "Create a product")
	@ApiResponse(responseCode = "201", description = "Created")
	@PostMapping
	public ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request) {
		ProductResponse created = service.create(request);
		// 201 Created, with a Location header pointing at the new resource.
		return ResponseEntity.created(URI.create("/api/v1/products/" + created.id())).body(created);
	}

	@Operation(summary = "Update a product")
	@PutMapping("/{id}")
	public ProductResponse update(@PathVariable Long id, @Valid @RequestBody UpdateProductRequest request) {
		return service.update(id, request);
	}

	@Operation(summary = "Delete a product that has no orders")
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Long id) {
		service.delete(id);
	}

}
