package vn.hagiang.common;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * UC-40: after the change is committed, clears our cache and then tells Next.js to drop its pages.
 * The person publishing does not wait for Next.js. When everything fails, the caches expire by TTL.
 */
@Component
class PublicRefresher {

	private static final Logger log = LoggerFactory.getLogger(PublicRefresher.class);

	private static final int ATTEMPTS = 4;

	private final PublicCache cache;

	private final String url;

	private final String secret;

	private final Duration retryDelay;

	/** HTTP/1.1, because the default asks to upgrade to HTTP/2 and Next.js hangs up on that. */
	private final HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
		.connectTimeout(Duration.ofSeconds(3)).build();

	private final ExecutorService worker = Executors
		.newSingleThreadExecutor(Thread.ofPlatform().daemon().name("public-refresher").factory());

	/** A batch of changes needs one call to Next.js, not one per item. */
	private final AtomicBoolean waiting = new AtomicBoolean();

	private volatile boolean cacheIsStale;

	PublicRefresher(PublicCache cache, @Value("${public-api.revalidate-url}") String url,
			@Value("${public-api.internal-secret}") String secret, @Value("${public-api.retry-delay}") Duration retryDelay) {
		this.cache = cache;
		this.url = url;
		this.secret = secret;
		this.retryDelay = retryDelay;
		// Checked here so that a bad value stops the start, and is never printed by the HTTP client later.
		if (!secret.isBlank() && !secret.matches("[!-~]{16,}")) {
			throw new IllegalStateException(
					"INTERNAL_API_SECRET needs at least 16 characters: letters, digits and signs, no spaces or line breaks");
		}
		if (url.isBlank() || secret.isBlank()) {
			log.warn("Next.js will not be told about changes: public-api.revalidate-url or internal-secret is not set");
		}
	}

	/** Not called when the transaction is rolled back (A2). */
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	void onChange(PublicDataChanged event) {
		clearCache();
		if (waiting.compareAndSet(false, true)) {
			worker.execute(this::refresh);
		}
	}

	private void refresh() {
		waiting.set(false);
		for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
			try {
				// Next.js reads from us, so it must not be told while our own cache is still old.
				if ((!cacheIsStale || clearCache()) && notifyNextJs()) {
					return;
				}
				if (attempt < ATTEMPTS) {
					Thread.sleep(retryDelay.multipliedBy(attempt));
				}
			}
			catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
				return;
			}
		}
		log.warn("Public pages could not be refreshed; they stay old until their caches expire");
	}

	private boolean clearCache() {
		try {
			cache.clear();
			cacheIsStale = false;
			return true;
		}
		catch (DataAccessException ex) {
			cacheIsStale = true;
			log.warn("Public cache not cleared: {}", ex.toString());
			return false;
		}
	}

	private boolean notifyNextJs() throws InterruptedException {
		if (url.isBlank() || secret.isBlank()) {
			return true;
		}
		try {
			HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(5))
				.header(InternalCalls.HEADER, secret).POST(BodyPublishers.noBody()).build();
			int status = http.send(request, BodyHandlers.discarding()).statusCode();
			if (status == 204) {
				return true;
			}
			log.warn("Next.js answered {} to a refresh", status);
		}
		catch (IOException ex) {
			log.warn("Next.js did not answer a refresh: {}", ex.toString());
		}
		return false;
	}

	@PreDestroy
	void stop() {
		worker.shutdownNow();
	}

}
