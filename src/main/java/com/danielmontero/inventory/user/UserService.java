package com.danielmontero.inventory.user;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.danielmontero.inventory.common.ConflictException;
import com.danielmontero.inventory.common.InvalidRequestException;

@Service
@Transactional(readOnly = true)
public class UserService {

	private final UserRepository users;

	private final PasswordEncoder passwordEncoder;

	public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
	}

	public Page<UserResponse> findAll(Pageable pageable) {
		return users.findAll(pageable).map(UserResponse::from);
	}

	/**
	 * Creates an account. Only the password's hash is stored.
	 */
	@Transactional
	public UserResponse create(String email, String password, Role role) {
		// Field validation counts characters; bcrypt's limit is in bytes, so it is checked here.
		if (!PasswordPolicy.isAcceptable(password)) {
			throw new InvalidRequestException("Password must be between %d characters and %d bytes long."
				.formatted(PasswordPolicy.MIN_LENGTH, PasswordPolicy.MAX_BYTES));
		}
		String normalizedEmail = UserAccount.normalizeEmail(email);
		if (users.existsByEmail(normalizedEmail)) {
			throw duplicateEmail();
		}
		try {
			UserAccount account = new UserAccount(normalizedEmail, passwordEncoder.encode(password), role);
			return UserResponse.from(users.saveAndFlush(account));
		}
		catch (DataIntegrityViolationException ex) {
			// Two requests created the same email at the same instant: the database's unique constraint
			// stopped the second one after the check above had already passed.
			throw duplicateEmail();
		}
	}

	private static ConflictException duplicateEmail() {
		return new ConflictException("An account with this email already exists");
	}

}
