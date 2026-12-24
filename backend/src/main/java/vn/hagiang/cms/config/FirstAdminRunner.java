package vn.hagiang.cms.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import vn.hagiang.cms.service.CmsUserService;

/** Without this nobody could sign in to create the first account. */
@Component
class FirstAdminRunner implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(FirstAdminRunner.class);

	private final CmsUserService users;

	private final String email;

	private final String password;

	FirstAdminRunner(CmsUserService users, @Value("${cms.bootstrap-admin-email}") String email,
			@Value("${cms.bootstrap-admin-password}") String password) {
		this.users = users;
		this.email = email;
		this.password = password;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (!email.isBlank() && !password.isBlank() && users.createFirstAdmin(email, password)) {
			log.info("Created the first CMS admin. Remove CMS_BOOTSTRAP_ADMIN_* from the environment.");
		}
	}

}
