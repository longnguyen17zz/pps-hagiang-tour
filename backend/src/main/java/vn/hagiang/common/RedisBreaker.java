package vn.hagiang.common;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Every call to a Redis that hangs costs seconds. After one failure the public API goes without it for a
 * moment, so a broken Redis makes one request slow and not all of them.
 */
@Component
public class RedisBreaker {

	private static final Logger log = LoggerFactory.getLogger(RedisBreaker.class);

	private static final long PAUSE = Duration.ofSeconds(10).toNanos();

	private volatile Long failedAt;

	public boolean isOpen() {
		Long since = failedAt;
		return since != null && System.nanoTime() - since < PAUSE;
	}

	public void failed(Exception ex) {
		failedAt = System.nanoTime();
		log.warn("Public API goes on without Redis for a moment: {}", ex.toString());
	}

}
