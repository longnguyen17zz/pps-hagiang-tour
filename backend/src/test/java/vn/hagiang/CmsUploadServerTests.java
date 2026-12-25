package vn.hagiang;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/** UC-24 A1 over a real connection: MockMvc skips the part of Tomcat that reads files. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class CmsUploadServerTests {

	private static final Pattern CSRF = Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"");

	private final HttpClient http = HttpClient.newHttpClient();

	@LocalServerPort
	int port;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	PasswordEncoder encoder;

	/** Kept by hand: the cookie is for https only. */
	private String cookie = "";

	@Test
	void upload_UC24_A1_namesTheLimitWhenAFileIsTooBig() throws Exception {
		signIn();
		String csrf = csrf(send(request("/cms/media/new").GET()).body());
		HttpResponse<String> answer = send(file("/cms/media", csrf, new byte[51 * 1024 * 1024]));
		assertThat(answer.statusCode()).isEqualTo(413);
		assertThat(answer.body()).contains("Ảnh tối đa 50MB");
	}

	@Test
	void upload_turnsStrangersAwayBeforeReadingTheFile() throws Exception {
		for (String path : new String[] { "/cms/login", "/cms/media" }) {
			HttpResponse<String> answer = send(file(path, "none", new byte[1024]));
			assertThat(answer.statusCode()).as(path).isEqualTo(302);
			assertThat(answer.headers().firstValue("Location").orElseThrow()).endsWith("/cms/login");
		}
		// Outside /cms the CSRF check would answer 403, after reading everything.
		assertThat(send(file("/TEST-anything", "none", new byte[1024])).statusCode()).isEqualTo(401);
	}

	private void signIn() throws Exception {
		String email = "test-" + UUID.randomUUID() + "@example.test";
		jdbc.update("insert into cms_user (email, password_hash, roles) values (?, ?, array['EDITOR'])", email,
				encoder.encode(CmsContentTestBase.PASSWORD));
		String csrf = csrf(send(request("/cms/login").GET()).body());
		String form = "email=" + encode(email) + "&password=" + encode(CmsContentTestBase.PASSWORD) + "&_csrf=" + encode(csrf);
		HttpResponse<String> answer = send(request("/cms/login").header("Content-Type", "application/x-www-form-urlencoded")
			.POST(BodyPublishers.ofString(form)));
		assertThat(answer.headers().firstValue("Location").orElseThrow()).endsWith("/cms");
	}

	private HttpRequest.Builder file(String path, String csrf, byte[] bytes) {
		String head = "--TEST\r\nContent-Disposition: form-data; name=\"_csrf\"\r\n\r\n" + csrf
				+ "\r\n--TEST\r\nContent-Disposition: form-data; name=\"file\"; filename=\"a.jpg\"\r\n\r\n";
		return request(path).header("Content-Type", "multipart/form-data; boundary=TEST").POST(BodyPublishers.concat(
				BodyPublishers.ofString(head), BodyPublishers.ofByteArray(bytes), BodyPublishers.ofString("\r\n--TEST--\r\n")));
	}

	private HttpRequest.Builder request(String path) {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).header("Accept", "text/html");
		return cookie.isEmpty() ? request : request.header("Cookie", cookie);
	}

	private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
		HttpResponse<String> answer = http.send(request.build(), BodyHandlers.ofString());
		answer.headers().firstValue("Set-Cookie").ifPresent(value -> cookie = value.substring(0, value.indexOf(';')));
		return answer;
	}

	private static String csrf(String page) {
		Matcher field = CSRF.matcher(page);
		assertThat(field.find()).isTrue();
		return field.group(1);
	}

	private static String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}

}
