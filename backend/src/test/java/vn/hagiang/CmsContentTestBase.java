package vn.hagiang;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** A signed-in editor and short ways to fill in and send CMS forms. All content is test-only. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
abstract class CmsContentTestBase {

	static final String PASSWORD = "TEST-mật-khẩu-1";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	PasswordEncoder encoder;

	/** Makes titles, and so slugs, unique per test. */
	String tag;

	UUID editorId;

	Cookie editor;

	String region;

	@BeforeEach
	void signInAsEditor() throws Exception {
		tag = "t" + UUID.randomUUID().toString().substring(0, 8);
		editorId = user("EDITOR");
		editor = signIn(editorId);
		region = regionId("DONG_VAN");
	}

	/** Smallest valid place, plus or overridden by extra fields. */
	String[] place(String name, String... extra) {
		return concat(new String[] { "vi.title", "TEST " + name + " " + tag, "regionId", region, "place.category", "PASS" }, extra);
	}

	UUID create(String kind, String... fields) throws Exception {
		return idFrom(send("/cms/content?kind=" + kind, fields).andReturn());
	}

	static UUID idFrom(MvcResult result) throws Exception {
		String url = result.getResponse().getRedirectedUrl();
		assertThat(url).as(result.getResponse().getContentAsString()).isNotNull();
		return UUID.fromString(url.substring(url.lastIndexOf('/') + 1));
	}

	ResultActions save(UUID id, int version, String... fields) throws Exception {
		return send("/cms/content/" + id, concat(new String[] { "version", String.valueOf(version) }, fields));
	}

	void submit(UUID id, int version) throws Exception {
		send("/cms/content/" + id + "/submit", "version", String.valueOf(version)).andExpect(status().is3xxRedirection());
	}

	void withdraw(UUID id) throws Exception {
		send("/cms/content/" + id + "/withdraw").andExpect(status().is3xxRedirection());
	}

	MvcResult remove(UUID id) throws Exception {
		return send("/cms/content/" + id + "/remove").andReturn();
	}

	MvcResult upload(UUID id, int version, String file) throws Exception {
		return mvc.perform(multipart("/cms/content/" + id + "/route")
			.file(new MockMultipartFile("file", "route.geojson", "application/json", file.getBytes()))
			.param("version", String.valueOf(version)).cookie(editor).with(csrf())).andExpect(status().is3xxRedirection()).andReturn();
	}

	String source(String type) throws Exception {
		return idFrom(send("/cms/sources", "type", type, "title", "TEST nguồn " + type + " " + tag, "url", "https://example.test/",
				"collectedBy", "TEST người thu thập").andReturn()).toString();
	}

	String locality(String regionId) throws Exception {
		send("/cms/regions/" + regionId + "/localities", "nameVi", "TEST Làng " + tag, "nameEn", "TEST Village " + tag);
		return one("select id::text from locality where name_vi = ?", "TEST Làng " + tag);
	}

	ResultActions search(String... filters) throws Exception {
		MockHttpServletRequestBuilder request = get("/cms/content").cookie(editor);
		for (int i = 0; i < filters.length; i += 2) {
			request.param(filters[i], filters[i + 1]);
		}
		return mvc.perform(request);
	}

	ResultActions send(String url, String... fields) throws Exception {
		Map<String, String> last = new LinkedHashMap<>();
		for (int i = 0; i < fields.length; i += 2) {
			last.put(fields[i], fields[i + 1]);
		}
		MockHttpServletRequestBuilder request = post(url).cookie(editor).with(csrf());
		last.forEach(request::param);
		return mvc.perform(request);
	}

	ResultActions open(String url) throws Exception {
		return mvc.perform(get(url).cookie(editor));
	}

	UUID user(String role) {
		return jdbc.queryForObject("insert into cms_user (email, password_hash, roles) values (?, ?, array[?]) returning id",
				UUID.class, "test-" + UUID.randomUUID() + "@example.test", encoder.encode(PASSWORD), role);
	}

	Cookie signIn(UUID user) throws Exception {
		String email = one("select email from cms_user where id = ?", user);
		return mvc.perform(post("/cms/login").with(csrf()).param("email", email).param("password", PASSWORD))
			.andExpect(redirectedUrl("/cms")).andReturn().getResponse().getCookie("HG_CMS");
	}

	String regionId(String code) {
		return one("select id::text from region where code = ?", code);
	}

	String title(UUID id) {
		return one("select title from translation where content_id = ? and locale = 'vi'", id);
	}

	String state(UUID id) {
		return one("select status from content_item where id = ?", id);
	}

	List<String> actions(UUID entityId) {
		return all("select action from audit_log where entity_id = ? order by created_at", entityId);
	}

	String one(String sql, Object... args) {
		return jdbc.queryForObject(sql, String.class, args);
	}

	List<String> all(String sql, Object... args) {
		return jdbc.queryForList(sql, String.class, args);
	}

	int count(String sql, Object... args) {
		return jdbc.queryForObject(sql, Integer.class, args);
	}

	static String[] concat(String[] first, String[] second) {
		String[] both = Arrays.copyOf(first, first.length + second.length);
		System.arraycopy(second, 0, both, first.length, second.length);
		return both;
	}

	interface Steps {

		void run() throws Exception;

	}

	/** Runs the steps in another person's session. */
	void as(Cookie person, Steps steps) throws Exception {
		Cookie before = editor;
		editor = person;
		try {
			steps.run();
		}
		finally {
			editor = before;
		}
	}

}
