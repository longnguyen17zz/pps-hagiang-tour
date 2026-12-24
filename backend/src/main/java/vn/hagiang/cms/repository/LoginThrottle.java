package vn.hagiang.cms.repository;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Repository;

import vn.hagiang.cms.domain.CmsUser;

/** D-18: five wrong passwords lock that email for 15 minutes, whether or not the account exists. */
@Repository
public class LoginThrottle {

	public static final int MAX_ATTEMPTS = 5;

	private static final Duration LOCK = Duration.ofMinutes(15);

	/** Counting and expiry in one step; attempts made while locked do not extend the lock. */
	private static final RedisScript<Long> COUNT = new DefaultRedisScript<>("""
			local n = redis.call('INCR', KEYS[1])
			if n <= tonumber(ARGV[1]) then redis.call('PEXPIRE', KEYS[1], ARGV[2]) end
			return n""", Long.class);

	private final StringRedisTemplate redis;

	LoginThrottle(StringRedisTemplate redis) {
		this.redis = redis;
	}

	/** Counted before the password is checked, so parallel guesses cannot slip past the limit. */
	public long countAttempt(String email) {
		return redis.execute(COUNT, List.of(key(email)), String.valueOf(MAX_ATTEMPTS), String.valueOf(LOCK.toMillis()));
	}

	public void reset(String email) {
		redis.delete(key(email));
	}

	private static String key(String email) {
		return "cms:login:" + CmsUser.sha256(email.strip().toLowerCase(Locale.ROOT));
	}

}
