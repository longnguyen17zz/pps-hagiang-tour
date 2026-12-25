package vn.hagiang.config;

import java.io.IOException;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.web.filter.OncePerRequestFilter;

import vn.hagiang.common.InternalCalls;

/**
 * NFR-SEC-01, UC-30 A5: a number of public API calls per address and minute. Next.js calls for many
 * visitors at once and is let through by its secret. Redis holds a hash of the address for one minute (NFR-SEC-02).
 */
class RateLimitFilter extends OncePerRequestFilter {

	private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);

	private static final int WINDOW_SECONDS = 60;

	private static final RedisScript<Long> COUNT = new DefaultRedisScript<>("""
			local n = redis.call('INCR', KEYS[1])
			if n == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]) end
			return n""", Long.class);

	private final StringRedisTemplate redis;

	private final PublicApiProperties settings;

	RateLimitFilter(StringRedisTemplate redis, PublicApiProperties settings) {
		this.redis = redis;
		this.settings = settings;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !path(request).startsWith("/api/");
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		if (InternalCalls.isInternal(request, settings.internalSecret()) || withinLimit(request)) {
			chain.doFilter(request, response);
			return;
		}
		response.setStatus(429);
		response.setHeader("Retry-After", String.valueOf(WINDOW_SECONDS));
		response.setContentType("application/problem+json");
		response.getWriter().write("{\"title\":\"Too Many Requests\",\"status\":429,\"detail\":\"Try again in a minute.\"}");
	}

	private boolean withinLimit(HttpServletRequest request) throws UnknownHostException {
		String path = path(request);
		String group = path.startsWith("/api/v1/search") ? "search" : path.startsWith("/api/v1/photos/") ? "photo" : "read";
		int limit = switch (group) {
			case "search" -> settings.searchPerMinute();
			case "photo" -> settings.photosPerMinute();
			default -> settings.readsPerMinute();
		};
		try {
			Long count = redis.execute(COUNT, List.of("public:rate:" + group + ":" + visitor(request.getRemoteAddr())),
					String.valueOf(WINDOW_SECONDS));
			return count <= limit;
		}
		catch (DataAccessException ex) {
			// Reading keeps working without Redis.
			log.warn("Rate limit not checked: {}", ex.toString());
			return true;
		}
	}

	/** One IPv6 customer owns a whole /64, so only that part counts. */
	private static String visitor(String address) throws UnknownHostException {
		InetAddress ip = InetAddress.getByName(address);
		byte[] bytes = ip instanceof Inet6Address ? Arrays.copyOf(ip.getAddress(), 8) : ip.getAddress();
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException(ex);
		}
	}

	/** Decoded, unlike getRequestURI: "/%61pi" must not get around the limit. */
	private static String path(HttpServletRequest request) {
		return request.getPathInfo() == null ? request.getServletPath() : request.getServletPath() + request.getPathInfo();
	}

}
