package com.danielmontero.inventory.auth;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Sign in and inspect the current token")
public class AuthController {

	private static final String ROLE_PREFIX = "ROLE_";

	private final AuthService service;

	public AuthController(AuthService service) {
		this.service = service;
	}

	@Operation(summary = "Sign in and get an access token")
	@SecurityRequirements // Public endpoint: no token needed.
	@PostMapping("/login")
	public TokenResponse login(@Valid @RequestBody LoginRequest request) {
		return service.login(request);
	}

	@Operation(summary = "Show the email and roles carried by the current token")
	@GetMapping("/me")
	public CurrentUserResponse me(Authentication authentication) {
		// Spring Security also adds internal authorities (such as how the caller authenticated).
		// Only the account's roles are part of this API.
		List<String> roles = authentication.getAuthorities()
			.stream()
			.map(GrantedAuthority::getAuthority)
			.filter(authority -> authority.startsWith(ROLE_PREFIX))
			.map(authority -> authority.substring(ROLE_PREFIX.length()))
			.sorted()
			.toList();
		return new CurrentUserResponse(authentication.getName(), roles);
	}

}
