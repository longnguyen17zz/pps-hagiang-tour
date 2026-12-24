package vn.hagiang.cms.service;

import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import vn.hagiang.cms.domain.CmsPrincipal;
import vn.hagiang.cms.domain.CmsUser;
import vn.hagiang.cms.repository.CmsUserRepository;
import vn.hagiang.cms.repository.LoginThrottle;

@Service
public class CmsLoginService {

	private final CmsUserRepository users;

	private final CmsUserService userService;

	private final LoginThrottle throttle;

	private final PasswordEncoder encoder;

	private final String decoyHash;

	CmsLoginService(CmsUserRepository users, CmsUserService userService, LoginThrottle throttle, PasswordEncoder encoder) {
		this.users = users;
		this.userService = userService;
		this.throttle = throttle;
		this.encoder = encoder;
		this.decoyHash = encoder.encode("decoy");
	}

	/**
	 * FR-CMS-07, UC-20. Empty for every kind of failure, so the caller cannot
	 * reveal whether the account exists, is locked or is disabled.
	 */
	public Optional<CmsPrincipal> login(String email, String password) {
		long attempt = throttle.countAttempt(email);
		if (attempt > LoginThrottle.MAX_ATTEMPTS) {
			return Optional.empty();
		}
		Optional<CmsUser> user = users.findByEmail(email.strip());
		// Always hash once, so an unknown email takes as long as a wrong password.
		boolean matches = encoder.matches(password, user.filter(CmsUser::hasPassword).map(CmsUser::passwordHash).orElse(decoyHash));
		Optional<CmsUser> accepted = user.filter(u -> matches && u.hasPassword() && u.active());
		if (accepted.isPresent()) {
			throttle.reset(email);
			userService.recordLogin(accepted.get());
		}
		else if (attempt == LoginThrottle.MAX_ATTEMPTS) {
			user.ifPresent(userService::recordLockout);
		}
		return accepted.map(CmsPrincipal::of);
	}

}
