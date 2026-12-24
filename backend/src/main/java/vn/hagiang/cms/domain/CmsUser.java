package vn.hagiang.cms.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

public record CmsUser(UUID id, String email, String passwordHash, Set<CmsRole> roles, boolean active,
		OffsetDateTime lastLoginAt) {

	/** Stored until the person sets a password; matches no password. */
	public static final String NO_PASSWORD = "!";

	public boolean hasPassword() {
		return !NO_PASSWORD.equals(passwordHash);
	}

	/** Changes whenever the password or roles change, which ends sessions opened before that. */
	public String stamp() {
		return sha256(passwordHash + new TreeSet<>(roles));
	}

	public static String sha256(String value) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException(ex);
		}
	}

}
