package com.danielmontero.inventory.security;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import com.danielmontero.inventory.user.UserAccount;
import com.danielmontero.inventory.user.UserRepository;

import jakarta.servlet.DispatcherType;

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(SecurityProperties.class)
class SecurityConfig {

	/** Name of the token claim that carries the account's roles. */
	static final String ROLES_CLAIM = "roles";

	private static final String USER = "USER";

	private static final String ADMIN = "ADMIN";

	/** The only endpoints that need no token: health check, API documentation, and sign-in. */
	private static final RequestMatcher PUBLIC_ENDPOINTS = publicEndpoints();

	private static RequestMatcher publicEndpoints() {
		PathPatternRequestMatcher.Builder path = PathPatternRequestMatcher.withDefaults();
		return new OrRequestMatcher(
				path.matcher(HttpMethod.GET, "/actuator/health"),
				path.matcher(HttpMethod.GET, "/actuator/health/**"),
				path.matcher(HttpMethod.GET, "/swagger-ui.html"),
				path.matcher(HttpMethod.GET, "/swagger-ui/**"),
				path.matcher(HttpMethod.GET, "/v3/api-docs"),
				path.matcher(HttpMethod.GET, "/v3/api-docs/**"),
				path.matcher(HttpMethod.POST, "/api/v1/auth/login"));
	}

	/**
	 * Who can call what. Rules are checked from top to bottom and the first match wins.
	 * Anything not listed is denied.
	 */
	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
			// CSRF attacks rely on the browser sending cookies automatically.
			// This API uses no cookies or sessions, only a token in the Authorization header.
			.csrf(AbstractHttpConfigurer::disable)
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(auth -> auth
				// Let Spring render its own error responses.
				.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
				.requestMatchers(PUBLIC_ENDPOINTS).permitAll()
				// Accounts are managed by administrators only, including reading the list.
				.requestMatchers("/api/v1/users/**").hasRole(ADMIN)
				// Any account with a role can read data and create orders.
				.requestMatchers(HttpMethod.GET, "/api/v1/**").hasAnyRole(USER, ADMIN)
				.requestMatchers(HttpMethod.HEAD, "/api/v1/**").hasAnyRole(USER, ADMIN)
				.requestMatchers(HttpMethod.POST, "/api/v1/orders").hasAnyRole(USER, ADMIN)
				// Every other change needs the ADMIN role.
				.requestMatchers("/api/v1/**").hasRole(ADMIN)
				.anyRequest().denyAll())
			.oauth2ResourceServer(oauth2 -> oauth2
				.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
				.authenticationEntryPoint(ProblemResponses.unauthorized())
				.accessDeniedHandler(ProblemResponses.forbidden()))
			.exceptionHandling(errors -> errors
				.authenticationEntryPoint(ProblemResponses.unauthorized())
				.accessDeniedHandler(ProblemResponses.forbidden()));
		return http.build();
	}

	/**
	 * Reads the token from the Authorization header, except on public endpoints.
	 * Without this, a client that still attaches an expired token could not even sign in again:
	 * the stale token would be rejected before the "public" rule is considered.
	 */
	@Bean
	BearerTokenResolver bearerTokenResolver() {
		DefaultBearerTokenResolver headerResolver = new DefaultBearerTokenResolver();
		return request -> PUBLIC_ENDPOINTS.matches(request) ? null : headerResolver.resolve(request);
	}

	/** Reads the "roles" claim of a token and turns each role into a Spring authority (ROLE_ADMIN, ROLE_USER). */
	private static JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
		authorities.setAuthoritiesClaimName(ROLES_CLAIM);
		authorities.setAuthorityPrefix("ROLE_");

		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(authorities);
		return converter;
	}

	/**
	 * Hashes passwords with bcrypt. The stored value is prefixed with the algorithm ("{bcrypt}..."),
	 * so the algorithm can be upgraded later without breaking existing accounts.
	 */
	@Bean
	PasswordEncoder passwordEncoder() {
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}

	/** Tells Spring Security how to find an account by email when someone signs in. */
	@Bean
	UserDetailsService userDetailsService(UserRepository users) {
		return email -> users.findByEmail(UserAccount.normalizeEmail(email))
			.map(account -> User.withUsername(account.getEmail())
				.password(account.getPasswordHash())
				.roles(account.getRole().name())
				.build())
			.orElseThrow(() -> new UsernameNotFoundException("Account not found"));
	}

	/** Checks an email and password against the stored hash. Used by the login endpoint. */
	@Bean
	AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
		return configuration.getAuthenticationManager();
	}

}
