package com.danielmontero.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.danielmontero.inventory.user.UserRepository;

/**
 * Starts the application with no security settings at all: no JWT_SECRET, no ADMIN_EMAIL, no ADMIN_PASSWORD.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class InventoryOrdersApiApplicationTests {

	@Autowired
	private UserRepository users;

	// Passing means: the app starts, Flyway migrations run, and every entity matches the schema.
	@Test
	void contextLoads() {
	}

	@Test
	void startsWithoutCreatingAnyDefaultAccount() {
		assertThat(users.count()).isZero();
	}

}
