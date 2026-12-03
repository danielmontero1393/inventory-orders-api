package com.danielmontero.inventory.common;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * General information shown at the top of the API documentation.
 * The endpoints themselves are discovered automatically from the controllers.
 */
@Configuration
public class OpenApiConfig {

	private static final String BEARER_SCHEME = "bearerAuth";

	@Bean
	OpenAPI apiInfo() {
		return new OpenAPI().info(new Info()
			.title("Inventory & Orders API")
			.description("REST API for managing products, customers, and orders. Sign in with /api/v1/auth/login and use the token with the Authorize button.")
			.version("v1")
			.contact(new Contact().name("Daniel Montero").url("https://github.com/danielmontero1393"))
			.license(new License().name("MIT").url("https://opensource.org/license/mit")))
			// Adds the "Authorize" button to Swagger UI and marks every endpoint as needing a token.
			// Public endpoints opt out with @SecurityRequirements.
			.components(new Components().addSecuritySchemes(BEARER_SCHEME,
					new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
			.addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
	}

}
