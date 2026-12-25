package vn.hagiang.common;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * What the public API has read, kept in Redis. Clearing starts a new generation of keys instead of
 * deleting some: one item shows up in lists, regions, itineraries, the map and the sitemap, and a
 * request that read the old data just before the change cannot put it back under the new generation.
 * Without Redis the API still answers, straight from the database.
 */
@Component
public class PublicCache {

	private static final Logger log = LoggerFactory.getLogger(PublicCache.class);

	private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

	private static final String GENERATION = "public:generation";

	private final StringRedisTemplate redis;

	private final JsonMapper json;

	private final RedisBreaker breaker;

	private final Duration ttl;

	PublicCache(StringRedisTemplate redis, JsonMapper json, RedisBreaker breaker, @Value("${public-api.cache-ttl}") Duration ttl) {
		this.redis = redis;
		this.json = json;
		this.breaker = breaker;
		this.ttl = ttl;
	}

	/** Only for keys that name existing data; anything a visitor can make up would fill the memory. */
	public <T> T get(String key, Class<T> type, Supplier<T> loader) {
		if (breaker.isOpen()) {
			return loader.get();
		}
		String fullKey;
		String hit;
		try {
			// The day is part of the key because a photo license can end at midnight (D-20).
			fullKey = "public:" + generation() + ":" + LocalDate.now(VIETNAM) + ":" + key;
			hit = redis.opsForValue().get(fullKey);
		}
		catch (DataAccessException ex) {
			breaker.failed(ex);
			return loader.get();
		}
		try {
			if (hit != null) {
				return json.readValue(hit, type);
			}
		}
		catch (JacksonException ex) {
			log.warn("Public cache entry not readable, using the database: {}", ex.toString());
		}
		T value = loader.get();
		try {
			redis.opsForValue().set(fullKey, json.writeValueAsString(value), ttl);
		}
		catch (DataAccessException ex) {
			breaker.failed(ex);
		}
		return value;
	}

	/** Old entries are never read again and expire on their own. */
	public void clear() {
		redis.opsForValue().set(GENERATION, UUID.randomUUID().toString());
	}

	/** A new release may expect other fields than the entries of the old one have. */
	@EventListener(ApplicationReadyEvent.class)
	void clearOnStart() {
		try {
			clear();
		}
		catch (DataAccessException ex) {
			log.warn("Public cache not cleared on start: {}", ex.toString());
		}
	}

	private String generation() {
		String current = redis.opsForValue().get(GENERATION);
		if (current == null) {
			redis.opsForValue().setIfAbsent(GENERATION, UUID.randomUUID().toString());
			current = redis.opsForValue().get(GENERATION);
		}
		return current;
	}

}
