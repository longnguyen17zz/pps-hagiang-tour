package vn.hagiang;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import vn.hagiang.cms.domain.CmsPrincipal;
import vn.hagiang.cms.domain.CmsRole;
import vn.hagiang.cms.domain.CmsUser;
import vn.hagiang.cms.service.CmsUserService;

/** HG-05a: UC-20, UC-21, UC-28. All accounts are test-only. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class CmsAccountTests {

	static final String PASSWORD = "TEST-mật-khẩu-1";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	StringRedisTemplate redis;

	@Autowired
	PasswordEncoder encoder;

	@Autowired
	CmsUserService service;

	String adminEmail;

	UUID adminId;

	Cookie admin;

	@BeforeEach
	void signInAsAdmin() throws Exception {
		adminEmail = email();
		adminId = user(adminEmail, "ADMIN");
		admin = signIn(adminEmail);
	}

	// UC-20

	@Test
	void login_UC20_opensHomeAndRecordsIt() throws Exception {
		open("/cms", admin).andExpect(status().isOk()).andExpect(content().string(containsString(adminEmail)));
		assertThat(actions(adminId)).containsExactly("LOGIN");
		assertThat(jdbc.queryForObject("select last_login_at is not null from cms_user where id = ?", Boolean.class, adminId))
			.isTrue();
	}

	@Test
	void login_UC20_setsAProtectedCookie() throws Exception {
		String cookie = login(adminEmail, PASSWORD).getResponse().getHeader("Set-Cookie");
		assertThat(cookie).startsWith("HG_CMS=").contains("Path=/cms").contains("HttpOnly").contains("Secure").contains("SameSite=Lax");
	}

	@Test
	void login_UC20_startsANewSession() throws Exception {
		MvcResult again = mvc.perform(post("/cms/login").cookie(admin).param("email", adminEmail).param("password", PASSWORD)
			.with(csrf())).andReturn();
		assertThat(again.getResponse().getCookie("HG_CMS").getValue()).isNotEqualTo(admin.getValue());
		open("/cms", admin).andExpect(redirectedUrl("/cms/login"));
	}

	@Test
	void login_UC20_A1_A3_refusesEveryFailureTheSameWay() throws Exception {
		String disabled = email();
		jdbc.update("update cms_user set is_active = false where id = ?", user(disabled, "EDITOR"));
		String noPassword = email();
		service.create(principal(), noPassword, Set.of(CmsRole.EDITOR));
		String[][] attempts = { { adminEmail, "TEST-wrong-password" }, { email(), PASSWORD }, { disabled, PASSWORD },
				{ noPassword, "!" }, { noPassword, "decoy" } };
		for (String[] attempt : attempts) {
			assertThat(login(attempt[0], attempt[1]).getResponse().getRedirectedUrl()).isEqualTo("/cms/login?error");
		}
	}

	@Test
	void login_UC20_A2_locksAfterFiveWrongPasswords() throws Exception {
		for (int i = 0; i < 4; i++) {
			login(adminEmail, "TEST-wrong-password");
		}
		assertThat(login(adminEmail, PASSWORD).getResponse().getRedirectedUrl()).isEqualTo("/cms");
		for (int i = 0; i < 5; i++) {
			// Other letter case and spaces must not give extra tries.
			login(i % 2 == 0 ? adminEmail.toUpperCase() : " " + adminEmail, "TEST-wrong-password");
		}
		assertThat(login(adminEmail, PASSWORD).getResponse().getRedirectedUrl()).isEqualTo("/cms/login?error");
		assertThat(actions(adminId)).filteredOn("LOGIN_LOCKED"::equals).hasSize(1);
		String key = "cms:login:" + CmsUser.sha256(adminEmail);
		assertThat(redis.getExpire(key)).isBetween(14 * 60L, 15 * 60L);
	}

	@Test
	void logout_UC20_endsTheSessionOnTheServer() throws Exception {
		mvc.perform(post("/cms/logout").cookie(admin).with(csrf())).andExpect(redirectedUrl("/cms/login?logout"));
		open("/cms", admin).andExpect(redirectedUrl("/cms/login"));
	}

	@Test
	void requestsWithoutCsrfTokenAreRefused() throws Exception {
		mvc.perform(post("/cms/users/" + adminId).cookie(admin).param("roles", "ADMIN")).andExpect(status().isForbidden());
		mvc.perform(post("/cms/login").param("email", adminEmail).param("password", PASSWORD)).andExpect(status().isForbidden());
	}

	@Test
	void pagesSendASecurityPolicy() throws Exception {
		mvc.perform(get("/cms/login"))
			.andExpect(status().isOk())
			.andExpect(header().string("Content-Security-Policy", containsString("frame-ancestors 'none'")));
	}

	// UC-21

	@Test
	void createUser_UC21_personSetsPasswordAndSignsIn() throws Exception {
		String email = email();
		String link = createUser(email, "EDITOR");
		assertThat(login(email, PASSWORD).getResponse().getRedirectedUrl()).isEqualTo("/cms/login?error");
		setPassword(link, PASSWORD).andExpect(redirectedUrl("/cms/login?password"));
		signIn(email);
		assertThat(actions(id(email))).containsExactly("USER_CREATED", "PASSWORD_LINK_ISSUED", "PASSWORD_SET", "LOGIN");
	}

	@Test
	void createUser_UC21_A1_refusesSameEmailInOtherCase() throws Exception {
		mvc.perform(post("/cms/users").cookie(admin).with(csrf()).param("email", adminEmail.toUpperCase()).param("roles", "EDITOR"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("Email này đã có tài khoản.")));
	}

	@ParameterizedTest
	@CsvSource({ "not-an-email,EDITOR,200", "'',EDITOR,200", "ok@example.test,'',200", "ok@example.test,ROOT,400" })
	void createUser_UC21_refusesInvalidInput(String email, String role, int expected) throws Exception {
		mvc.perform(post("/cms/users").cookie(admin).with(csrf()).param("email", email).param("roles", role))
			.andExpect(status().is(expected));
		assertThat(jdbc.queryForObject("select count(*) from cms_user where email = ?", Integer.class, email)).isZero();
	}

	@Test
	void passwordLink_UC21_A2_A3_worksOnceAndReplacesTheOldOne() throws Exception {
		String email = email();
		String first = createUser(email, "EDITOR");
		String second = linkFrom(mvc.perform(post("/cms/users/" + id(email) + "/password-link").cookie(admin).with(csrf())).andReturn());
		setPassword(first, PASSWORD).andExpect(content().string(containsString("Liên kết đã dùng hoặc hết hạn")));
		setPassword(second, PASSWORD).andExpect(status().is3xxRedirection());
		setPassword(second, PASSWORD + "2").andExpect(content().string(containsString("Liên kết đã dùng hoặc hết hạn")));
		signIn(email);
	}

	@Test
	void passwordLink_UC21_expiresAfterADayAndIsStoredHashed() throws Exception {
		String email = email();
		String link = createUser(email, "EDITOR");
		String key = "cms:password-link:" + id(email);
		assertThat(redis.getExpire(key)).isBetween(24 * 3600L - 60, 24 * 3600L);
		assertThat(link).doesNotContain(redis.opsForValue().get(key));
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "x", ".", "not-a-uuid.token", "00000000-0000-0000-0000-000000000000.token" })
	void passwordLink_UC21_A3_refusesMadeUpTokens(String token) throws Exception {
		mvc.perform(get("/cms/set-password").param("token", token)).andExpect(status().isOk())
			.andExpect(content().string(containsString("Liên kết đã dùng hoặc hết hạn")));
		setPassword(token, PASSWORD).andExpect(status().isOk())
			.andExpect(content().string(containsString("Liên kết đã dùng hoặc hết hạn")));
	}

	@Test
	void password_D18_needsTwelveCharactersAndKeepsTheLinkUsable() throws Exception {
		String link = createUser(email(), "EDITOR");
		setPassword(link, "12345678901").andExpect(content().string(containsString("ít nhất 12 ký tự")));
		setPassword(link, "ậ".repeat(40)).andExpect(content().string(containsString("Mật khẩu quá dài")));
		mvc.perform(post("/cms/set-password").with(csrf()).param("token", link).param("password", PASSWORD).param("repeat", "khác"))
			.andExpect(content().string(containsString("không giống nhau")));
		setPassword(link, "123456789012").andExpect(status().is3xxRedirection());
	}

	@Test
	void changeAccess_UC21_A4_endsOpenSessions() throws Exception {
		String email = email();
		UUID id = user(email, "EDITOR");
		Cookie session = signIn(email);
		update(id, true, "PUBLISHER").andExpect(redirectedUrl("/cms/users/" + id));
		open("/cms", session).andExpect(redirectedUrl("/cms/login?expired"));

		session = signIn(email);
		open("/cms/audit", session).andExpect(status().isOk());
		update(id, false, "PUBLISHER");
		open("/cms", session).andExpect(redirectedUrl("/cms/login?expired"));
		assertThat(jdbc.queryForObject("select after ->> 'is_active' from audit_log where entity_id = ? and action = "
				+ "'USER_ACCESS_CHANGED' order by created_at desc limit 1", String.class, id)).isEqualTo("false");
	}

	@Test
	void disableUser_UC21_A4_cancelsThePasswordLink() throws Exception {
		String email = email();
		String link = createUser(email, "EDITOR");
		update(id(email), false, "EDITOR");
		update(id(email), true, "EDITOR");
		setPassword(link, PASSWORD).andExpect(content().string(containsString("Liên kết đã dùng hoặc hết hạn")));
	}

	@Test
	void changeAccess_UC21_A5_adminCannotDisableSelf() throws Exception {
		user(email(), "ADMIN");
		update(adminId, false, "ADMIN");
		assertThat(jdbc.queryForObject("select is_active from cms_user where id = ?", Boolean.class, adminId)).isTrue();
	}

	@Test
	void changeAccess_UC21_A5_keepsTheLastAdmin() throws Exception {
		jdbc.update("update cms_user set is_active = false where id <> ?", adminId);
		// An invited admin who has not set a password cannot sign in, so does not count.
		createUser(email(), "ADMIN");
		update(adminId, true, "EDITOR");
		assertThat(jdbc.queryForObject("select 'ADMIN' = any (roles) from cms_user where id = ?", Boolean.class, adminId)).isTrue();

		user(email(), "ADMIN");
		update(adminId, true, "EDITOR");
		assertThat(jdbc.queryForObject("select 'ADMIN' = any (roles) from cms_user where id = ?", Boolean.class, adminId)).isFalse();
	}

	@ParameterizedTest
	@ValueSource(strings = { "EDITOR", "PUBLISHER" })
	void users_UC21_areForAdminsOnly(String role) throws Exception {
		Cookie session = signInAs(role);
		open("/cms/users", session).andExpect(status().isForbidden()).andExpect(forwardedUrl("/cms/denied"));
		open("/cms/users/" + adminId, session).andExpect(status().isForbidden());
		mvc.perform(post("/cms/users").cookie(session).with(csrf()).param("email", email()).param("roles", "ADMIN"))
			.andExpect(status().isForbidden());
		mvc.perform(post("/cms/users/" + adminId).cookie(session).with(csrf()).param("roles", "ADMIN")).andExpect(status().isForbidden());
		mvc.perform(post("/cms/users/" + adminId + "/password-link").cookie(session).with(csrf())).andExpect(status().isForbidden());
	}

	@Test
	void everythingNeedsSignIn() throws Exception {
		for (String path : new String[] { "/cms", "/cms/users", "/cms/users/new", "/cms/audit", "/cms/anything" }) {
			mvc.perform(get(path)).andExpect(redirectedUrl("/cms/login"));
		}
		mvc.perform(get("/api/v1/anything").cookie(admin)).andExpect(status().isUnauthorized());
	}

	@Test
	void unknownUserIsNotFound() throws Exception {
		open("/cms/users/" + UUID.randomUUID(), admin).andExpect(status().isNotFound());
	}

	@Test
	void pagesRenderForAdmin() throws Exception {
		open("/cms/users", admin).andExpect(status().isOk()).andExpect(content().string(containsString(adminEmail)));
		open("/cms/users/new", admin).andExpect(status().isOk());
		open("/cms/users/" + adminId, admin).andExpect(status().isOk()).andExpect(content().string(not(containsString("{bcrypt}"))));
	}

	@Test
	void firstAdmin_isCreatedOnlyWhenNoneCanSignIn() {
		assertThat(service.createFirstAdmin(email(), PASSWORD)).isFalse();
		jdbc.update("update cms_user set is_active = false");
		String email = email();
		assertThat(service.createFirstAdmin(email, PASSWORD)).isTrue();
		assertThat(service.createFirstAdmin(email(), PASSWORD)).isFalse();
		assertThat(jdbc.queryForObject("select roles::text from cms_user where email = ?", String.class, email)).isEqualTo("{ADMIN}");
	}

	// UC-28

	@Test
	void audit_UC28_filtersByPersonActionAndDay() throws Exception {
		open("/cms/audit?actor=" + adminEmail + "&action=LOGIN", admin).andExpect(status().isOk())
			.andExpect(content().string(containsString(adminId.toString())));
		open("/cms/audit?actor=" + adminEmail + "&action=PASSWORD_SET", admin)
			.andExpect(content().string(containsString("Không có dòng nào khớp")));
		open("/cms/audit?actor=" + adminEmail + "&to=2020-01-01", admin)
			.andExpect(content().string(containsString("Không có dòng nào khớp")));
		String today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).toString();
		open("/cms/audit?actor=" + adminEmail + "&from=" + today + "&to=" + today, admin)
			.andExpect(content().string(containsString(adminId.toString())));
	}

	@ParameterizedTest
	@ValueSource(strings = { "from=abc", "page=-1", "page=999999999", "actor=%25", "action='" })
	void audit_UC28_survivesOddFilters(String query) throws Exception {
		mvc.perform(get(URI.create("/cms/audit?" + query)).cookie(admin)).andExpect(status().isOk());
	}

	@Test
	void audit_UC28_A1_isClosedToEditors() throws Exception {
		open("/cms/audit", signInAs("EDITOR")).andExpect(status().isForbidden());
		open("/cms/audit", signInAs("PUBLISHER")).andExpect(status().isOk());
	}

	@Test
	void audit_UC28_neverHoldsSecretsOrEmails() throws Exception {
		String email = email();
		String link = createUser(email, "EDITOR");
		setPassword(link, PASSWORD);
		String all = String.join("\n", jdbc.queryForList(
				"select concat(before::text, after::text) from audit_log where entity_id = ?", String.class, id(email)));
		assertThat(all).doesNotContain(link, PASSWORD, email, "bcrypt");
	}

	private CmsPrincipal principal() {
		return CmsPrincipal.of(service.find(adminId).orElseThrow());
	}

	private static String email() {
		return "test-" + UUID.randomUUID() + "@example.test";
	}

	private UUID user(String email, String role) {
		return jdbc.queryForObject("insert into cms_user (email, password_hash, roles) values (?, ?, array[?]) returning id",
				UUID.class, email, encoder.encode(PASSWORD), role);
	}

	private UUID id(String email) {
		return jdbc.queryForObject("select id from cms_user where email = ?", UUID.class, email);
	}

	private Cookie signInAs(String role) throws Exception {
		String email = email();
		user(email, role);
		return signIn(email);
	}

	private Cookie signIn(String email) throws Exception {
		MvcResult result = login(email, PASSWORD);
		assertThat(result.getResponse().getRedirectedUrl()).isEqualTo("/cms");
		return result.getResponse().getCookie("HG_CMS");
	}

	private MvcResult login(String email, String password) throws Exception {
		return mvc.perform(post("/cms/login").with(csrf()).param("email", email).param("password", password)).andReturn();
	}

	private ResultActions open(String url, Cookie session) throws Exception {
		return mvc.perform(get(url).cookie(session));
	}

	private String createUser(String email, String role) throws Exception {
		return linkFrom(mvc.perform(post("/cms/users").cookie(admin).with(csrf()).param("email", email).param("roles", role))
			.andReturn());
	}

	private static String linkFrom(MvcResult result) {
		return ((String) result.getFlashMap().get("link")).split("token=")[1];
	}

	private ResultActions setPassword(String token, String password) throws Exception {
		return mvc.perform(post("/cms/set-password").with(csrf()).param("token", token).param("password", password)
			.param("repeat", password));
	}

	private ResultActions update(UUID id, boolean active, String role) throws Exception {
		return mvc.perform(post("/cms/users/" + id).cookie(admin).with(csrf()).param("roles", role)
			.param("active", String.valueOf(active)));
	}

	private List<String> actions(UUID entityId) {
		return jdbc.queryForList("select action from audit_log where entity_id = ? order by created_at", String.class, entityId);
	}

}
