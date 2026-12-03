package com.danielmontero.inventory.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.danielmontero.inventory.security.SecurityProperties;

/**
 * Creates the first ADMIN account at startup from ADMIN_EMAIL and ADMIN_PASSWORD.
 * Only administrators can create accounts, so this is how the very first one comes to exist.
 * There are no default credentials: if the variables are not set, no account is created.
 */
@Component
class AdminBootstrap implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

	private final SecurityProperties properties;

	private final UserRepository users;

	private final UserService userService;

	AdminBootstrap(SecurityProperties properties, UserRepository users, UserService userService) {
		this.properties = properties;
		this.users = users;
		this.userService = userService;
	}

	@Override
	public void run(ApplicationArguments args) {
		String email = properties.admin().email();
		String password = properties.admin().password();
		boolean hasEmail = email != null && !email.isBlank();
		boolean hasPassword = password != null && !password.isBlank();

		if (!hasEmail && !hasPassword) {
			return;
		}
		if (!hasEmail || !hasPassword) {
			throw new IllegalStateException("Set both ADMIN_EMAIL and ADMIN_PASSWORD, or neither.");
		}

		var existing = users.findByEmail(UserAccount.normalizeEmail(email));
		if (existing.isPresent()) {
			// Never overwrite an existing account's password or role. But say so, instead of failing silently.
			if (existing.get().getRole() != Role.ADMIN) {
				log.warn("ADMIN_EMAIL belongs to an existing account that is not an administrator. "
						+ "No administrator was created.");
			}
			return;
		}
		if (!PasswordPolicy.isAcceptable(password)) {
			throw new IllegalStateException("ADMIN_PASSWORD must be between %d characters and %d bytes long."
				.formatted(PasswordPolicy.MIN_LENGTH, PasswordPolicy.MAX_BYTES));
		}

		userService.create(email, password, Role.ADMIN);
		log.info("Created the initial administrator account.");
	}

}
