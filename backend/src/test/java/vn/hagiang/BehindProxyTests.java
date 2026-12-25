package vn.hagiang;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;

/** Over real HTTP, because MockMvc skips the server part that reads what the proxy in front adds. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "public-api.internal-secret=TEST-secret")
class BehindProxyTests {

	private final HttpClient http = HttpClient.newHttpClient();

	@Value("${local.server.port}")
	int port;

	@Test
	void rateLimit_UC30_A5_countsVisitorsBehindTheProxyApart() throws Exception {
		String visitor = "203.0.113." + ThreadLocalRandom.current().nextInt(100);
		String search = "/api/v1/search?locale=vi&q=";
		for (int i = 0; i < 30; i++) {
			assertThat(get(search, "X-Forwarded-For", visitor).statusCode()).isEqualTo(200);
		}
		assertThat(get(search, "X-Forwarded-For", visitor).statusCode()).isEqualTo(429);
		assertThat(get(search, "X-Forwarded-For", "203.0.113.200").statusCode()).isEqualTo(200);
		// A visitor can send the header too; the proxy adds the real address at the end.
		assertThat(get(search, "X-Forwarded-For", "192.0.2.1, " + visitor).statusCode()).isEqualTo(429);
		assertThat(get("/api/v1/%73earch?locale=vi&q=", "X-Forwarded-For", visitor).statusCode()).isEqualTo(429);
		assertThat(get(search, "X-Forwarded-For", visitor, "X-Internal-Secret", "wrong").statusCode()).isEqualTo(429);
		assertThat(get(search, "X-Forwarded-For", visitor, "X-Internal-Secret", "TEST-secret").statusCode()).isEqualTo(200);
	}

	@Test
	void forgedHost_isNotUsedInOurOwnLinks() throws Exception {
		HttpResponse<String> login = get("/cms", "X-Forwarded-Host", "evil.test", "X-Forwarded-Port", "666", "X-Forwarded-Proto", "https");
		assertThat(login.statusCode()).isEqualTo(302);
		assertThat(login.headers().firstValue("Location").orElseThrow()).doesNotContain("evil", "666");
	}

	private HttpResponse<String> get(String path, String... headers) throws Exception {
		return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).headers(headers).build(),
				BodyHandlers.ofString());
	}

}
