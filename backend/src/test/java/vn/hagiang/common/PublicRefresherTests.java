package vn.hagiang.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.QueryTimeoutException;

/** UC-40 step 2 and A1. A small web server stands in for Next.js. */
class PublicRefresherTests {

	private final PublicCache cache = mock();

	private final List<String> calls = new CopyOnWriteArrayList<>();

	/** Next.js hangs up on a request to upgrade; this server would not notice. */
	private final List<String> upgrades = new CopyOnWriteArrayList<>();

	private final CountDownLatch hold = new CountDownLatch(1);

	/** Answers in order; the last one repeats. */
	private volatile int[] answers = { 204 };

	private volatile boolean slow;

	private HttpServer nextJs;

	private PublicRefresher refresher;

	@BeforeEach
	void start() throws Exception {
		nextJs = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		nextJs.createContext("/", exchange -> {
			calls.add(exchange.getRequestMethod() + " " + exchange.getRequestURI() + " " + exchange.getRequestHeaders().getFirst("X-Internal-Secret"));
			upgrades.addAll(exchange.getRequestHeaders().getOrDefault("Upgrade", List.of()));
			if (slow) {
				try {
					hold.await(4, TimeUnit.SECONDS);
				}
				catch (InterruptedException ex) {
					Thread.currentThread().interrupt();
				}
			}
			exchange.sendResponseHeaders(answers[Math.min(calls.size(), answers.length) - 1], -1);
			exchange.close();
		});
		nextJs.start();
		refresher = refresher("http://localhost:" + nextJs.getAddress().getPort() + "/refresh", "TEST-secret-0123456789");
	}

	@AfterEach
	void stop() {
		refresher.stop();
		nextJs.stop(0);
	}

	private PublicRefresher refresher(String url, String secret) {
		return new PublicRefresher(cache, url, secret, Duration.ofMillis(20));
	}

	@Test
	void change_UC40_clearsTheCacheAndTellsNextJsOnce() throws Exception {
		refresher.onChange(new PublicDataChanged());
		verify(cache).clear();
		awaitCalls(1);
		assertThat(calls).containsExactly("POST /refresh TEST-secret-0123456789");
		assertThat(upgrades).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = { "short", "0123456789012345\n", "mật-khẩu-0123456789", "with space 0123456789" })
	void badSecret_stopsTheStartWithoutBeingShown(String secret) {
		assertThatThrownBy(() -> refresher("http://localhost", secret)).isInstanceOf(IllegalStateException.class)
			.hasMessageNotContaining(secret.strip());
	}

	@Test
	void change_UC40_A1_triesAgainThenGivesUp() throws Exception {
		answers = new int[] { 500, 500, 204 };
		refresher.onChange(new PublicDataChanged());
		awaitCalls(3);
		answers = new int[] { 500 };
		refresher.onChange(new PublicDataChanged());
		awaitCalls(7);
	}

	@Test
	void change_UC40_tellsNextJsOnlyAfterTheOwnCacheIsCleared() throws Exception {
		doThrow(new QueryTimeoutException("TEST")).doThrow(new QueryTimeoutException("TEST")).doNothing().when(cache).clear();
		refresher.onChange(new PublicDataChanged());
		verify(cache, timeout(2000).times(3)).clear();
		awaitCalls(1);
	}

	@Test
	void change_UC40_batchNeedsOneMoreCallNotOnePerItem() throws Exception {
		doNothing().when(cache).clear();
		slow = true;
		refresher.onChange(new PublicDataChanged());
		awaitCalls(1);
		for (int i = 0; i < 20; i++) {
			refresher.onChange(new PublicDataChanged());
		}
		slow = false;
		hold.countDown();
		awaitCalls(2);
		verify(cache, times(21)).clear();
	}

	@Test
	void withoutASecretNextJsIsNotCalled() throws Exception {
		PublicRefresher off = refresher("http://localhost:" + nextJs.getAddress().getPort(), "");
		off.onChange(new PublicDataChanged());
		awaitCalls(0);
		off.stop();
	}

	/** Exactly this many: waits until they are there, then a little for one too many. */
	private void awaitCalls(int count) throws InterruptedException {
		for (int i = 0; i < 200 && calls.size() < count; i++) {
			Thread.sleep(20);
		}
		Thread.sleep(300);
		assertThat(calls).hasSize(count);
	}

}
