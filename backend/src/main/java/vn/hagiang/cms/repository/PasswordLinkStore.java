package vn.hagiang.cms.repository;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import vn.hagiang.cms.domain.CmsUser;

/** One-time links for setting a password (D-18: 24 hours). Redis holds only the token's hash. */
@Repository
public class PasswordLinkStore {

	private static final Duration TTL = Duration.ofHours(24);

	private final StringRedisTemplate redis;

	private final SecureRandom random = new SecureRandom();

	PasswordLinkStore(StringRedisTemplate redis) {
		this.redis = redis;
	}

	/** Replaces any earlier link of the same user. */
	public String issue(UUID userId) {
		byte[] bytes = new byte[32];
		random.nextBytes(bytes);
		String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		redis.opsForValue().set(key(userId), CmsUser.sha256(token), TTL);
		return userId + "." + token;
	}

	public Optional<UUID> findUser(String link) {
		return parse(link).filter(p -> p.hash().equals(redis.opsForValue().get(key(p.userId())))).map(Parsed::userId);
	}

	/** True for exactly one caller, even when the form is submitted twice at once. */
	public boolean consume(String link) {
		return parse(link)
			.filter(p -> p.hash().equals(redis.opsForValue().get(key(p.userId()))))
			.map(p -> Boolean.TRUE.equals(redis.delete(key(p.userId()))))
			.orElse(false);
	}

	public void revoke(UUID userId) {
		redis.delete(key(userId));
	}

	private static Optional<Parsed> parse(String link) {
		int dot = link.indexOf('.');
		if (dot < 0) {
			return Optional.empty();
		}
		try {
			return Optional.of(new Parsed(UUID.fromString(link.substring(0, dot)), CmsUser.sha256(link.substring(dot + 1))));
		}
		catch (IllegalArgumentException ex) {
			return Optional.empty();
		}
	}

	private static String key(UUID userId) {
		return "cms:password-link:" + userId;
	}

	private record Parsed(UUID userId, String hash) {
	}

}
