package vn.hagiang;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class BackendApplicationTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	StringRedisTemplate redis;

	@Test
	void healthIsPublicAndHidesDetails() throws Exception {
		mvc.perform(get("/actuator/health"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("UP"))
			.andExpect(jsonPath("$.components").doesNotExist());
	}

	@Test
	void everythingElseIsDeniedByDefault() throws Exception {
		mvc.perform(get("/api/v1/anything")).andExpect(status().isUnauthorized());
		mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
		mvc.perform(post("/api/v1/anything")).andExpect(status().isForbidden());
	}

	@Test
	void apiDocsAreOffByDefault() throws Exception {
		mvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
	}

	@Test
	void flywayEnablesPostgis() {
		Boolean within = jdbc.queryForObject(
				"select ST_DWithin(ST_MakePoint(104.98, 22.82)::geography, ST_MakePoint(104.99, 22.82)::geography, 2000)",
				Boolean.class);
		assertThat(within).isTrue();
	}

	@Test
	void redisRoundTrips() {
		redis.opsForValue().set("smoke", "ok");
		assertThat(redis.opsForValue().get("smoke")).isEqualTo("ok");
	}

}
