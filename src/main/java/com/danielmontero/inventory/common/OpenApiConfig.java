package com.danielmontero.inventory.common;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;

/**
 * General information shown at the top of the API documentation.
 * The endpoints themselves are discovered automatically from the controllers.
 */
@Configuration
public class OpenApiConfig {

	@Bean
	OpenAPI apiInfo() {
		return new OpenAPI().info(new Info()
			.title("Inventory & Orders API")
			.description("REST API for managing products, customers, and orders.")
			.version("v1")
			.contact(new Contact().name("Daniel Montero").url("https://github.com/danielmontero1393"))
			.license(new License().name("MIT").url("https://opensource.org/license/mit")));
	}

}
