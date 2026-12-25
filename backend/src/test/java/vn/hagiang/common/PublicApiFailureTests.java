package vn.hagiang.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;

import tools.jackson.databind.json.JsonMapper;

class PublicApiFailureTests {

	@PublicApi
	static class Broken {

		@GetMapping("/broken")
		String broken() {
			throw new IllegalStateException("TEST select secret from inside");
		}

	}

	@Test
	void error_NFR_SEC_01_saysNothingAboutTheInside() throws Exception {
		String body = MockMvcBuilders.standaloneSetup(new Broken()).setControllerAdvice(new PublicApiErrors()).build()
			.perform(get("/broken")).andExpect(status().isInternalServerError()).andReturn().getResponse().getContentAsString();
		assertThat(body).contains("500").doesNotContain("TEST", "select", "Exception");
	}

	/** A server that accepts connections and never answers, which is worse than one that is off. */
	@Test
	void hangingRedis_slowsDownOneRequestAndNotTheNext() throws Exception {
		try (ServerSocket silent = new ServerSocket(0, 50, InetAddress.getLoopbackAddress())) {
			LettuceConnectionFactory factory = new LettuceConnectionFactory(
					new RedisStandaloneConfiguration("127.0.0.1", silent.getLocalPort()),
					LettuceClientConfiguration.builder().commandTimeout(Duration.ofMillis(500)).shutdownTimeout(Duration.ZERO).build());
			factory.afterPropertiesSet();
			factory.start();
			try {
				PublicCache cache = new PublicCache(new StringRedisTemplate(factory), new JsonMapper(), new RedisBreaker(),
						Duration.ofMinutes(1));
				assertThat(cache.get("TEST", String.class, () -> "from the database")).isEqualTo("from the database");
				long start = System.nanoTime();
				for (int i = 0; i < 100; i++) {
					assertThat(cache.get("TEST", String.class, () -> "again")).isEqualTo("again");
				}
				assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofMillis(400));
			}
			finally {
				factory.destroy();
			}
		}
	}

}
