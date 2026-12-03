package com.danielmontero.inventory.user;

import java.time.Instant;

// The password hash is deliberately not part of any response.
public record UserResponse(Long id, String email, Role role, Instant createdAt) {

	static UserResponse from(UserAccount account) {
		return new UserResponse(account.getId(), account.getEmail(), account.getRole(), account.getCreatedAt());
	}

}
