package com.danielmontero.inventory.auth;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

import com.danielmontero.inventory.security.TokenService;
import com.danielmontero.inventory.security.TokenService.IssuedToken;
import com.danielmontero.inventory.user.UserAccount;
import com.danielmontero.inventory.user.UserRepository;

@Service
public class AuthService {

	private final UserRepository users;

	private final AuthenticationManager authenticationManager;

	private final TokenService tokens;

	public AuthService(UserRepository users, AuthenticationManager authenticationManager, TokenService tokens) {
		this.users = users;
		this.authenticationManager = authenticationManager;
		this.tokens = tokens;
	}

	/**
	 * Checks the credentials and issues an access token.
	 * Throws BadCredentialsException if the email or the password is wrong, without saying which one.
	 */
	public TokenResponse login(LoginRequest request) {
		String email = UserAccount.normalizeEmail(request.email());
		// For an unknown email this still runs a password check, so both failures take about the same time.
		authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));

		// The role comes from the database, never from the request.
		UserAccount account = users.findByEmail(email)
			.orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
		IssuedToken token = tokens.issue(account.getEmail(), account.getRole());
		return TokenResponse.bearer(token.value(), token.expiresInSeconds());
	}

}
