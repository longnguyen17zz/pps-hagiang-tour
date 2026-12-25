package vn.hagiang.common;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import jakarta.servlet.http.HttpServletRequest;

/** Calls between this server and Next.js carry a shared secret, in both directions. */
public final class InternalCalls {

	public static final String HEADER = "X-Internal-Secret";

	private InternalCalls() {
	}

	/** No secret configured means no call counts as internal. */
	public static boolean isInternal(HttpServletRequest request, String secret) {
		String sent = request.getHeader(HEADER);
		return !secret.isBlank() && sent != null
				&& MessageDigest.isEqual(sent.getBytes(StandardCharsets.UTF_8), secret.getBytes(StandardCharsets.UTF_8));
	}

}
