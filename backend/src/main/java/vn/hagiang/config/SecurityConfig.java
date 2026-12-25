package vn.hagiang.config;

import jakarta.servlet.DispatcherType;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.CsrfFilter;

import vn.hagiang.common.RedisBreaker;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PublicApiProperties.class)
class SecurityConfig {

	/** Read-only, open to everyone, and only ever published content. */
	private static final String[] PUBLIC_API = { "/api/v1/regions", "/api/v1/regions/{slug}", "/api/v1/places",
			"/api/v1/places/{slug}", "/api/v1/itineraries", "/api/v1/itineraries/{slug}", "/api/v1/map/features",
			"/api/v1/services", "/api/v1/transport-routes", "/api/v1/guides", "/api/v1/guides/{slug}", "/api/v1/search",
			"/api/v1/sitemap-entries", "/api/v1/photo-credits", "/api/v1/photos/{id}", "/api/v1/photos/{id}/thumb" };

	/** Everything outside /cms. Deny by default: every new endpoint must be opened here explicitly. */
	@Bean
	SecurityFilterChain apiSecurity(HttpSecurity http, StringRedisTemplate redis, RedisBreaker breaker,
			PublicApiProperties publicApi) throws Exception {
		http.authorizeHttpRequests(auth -> auth
				// Lets the container render an error that another chain already decided on.
				.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
				.requestMatchers("/actuator/health/**").permitAll()
				.requestMatchers(HttpMethod.GET, PUBLIC_API).permitAll()
				.requestMatchers(HttpMethod.HEAD, PUBLIC_API).permitAll()
				// springdoc is switched off unless API_DOCS_ENABLED=true (dev only).
				.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
				.anyRequest().authenticated())
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.addFilterBefore(new RateLimitFilter(redis, breaker, publicApi), CsrfFilter.class)
			.addFilterBefore(new UploadFilter(null), CsrfFilter.class)
			.exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
		return http.build();
	}

}
