package com.danielmontero.inventory.user;

import java.net.URI;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.danielmontero.inventory.common.PageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Account management. Every endpoint here is restricted to administrators (see SecurityConfig):
 * there is no public sign-up, because any account can read customer and order data.
 */
@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "Accounts that can sign in (administrators only)")
public class UserController {

	private final UserService service;

	public UserController(UserService service) {
		this.service = service;
	}

	@Operation(summary = "List accounts")
	@GetMapping
	public PageResponse<UserResponse> list(@ParameterObject @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
		return PageResponse.from(service.findAll(pageable));
	}

	@Operation(summary = "Create an account with the given role")
	@ApiResponse(responseCode = "201", description = "Created")
	@PostMapping
	public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
		UserResponse created = service.create(request.email(), request.password(), request.role());
		return ResponseEntity.created(URI.create("/api/v1/users/" + created.id())).body(created);
	}

}
