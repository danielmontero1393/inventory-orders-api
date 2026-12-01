package com.danielmontero.inventory;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class InventoryOrdersApiApplicationTests {

	// Passing means: the app starts, Flyway migrations run, and every entity matches the schema.
	@Test
	void contextLoads() {
	}

}
