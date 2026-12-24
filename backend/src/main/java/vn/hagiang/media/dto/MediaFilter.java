package vn.hagiang.media.dto;

/** need: EXPIRING or CONSENT, or null for every photo. */
public record MediaFilter(String q, Need need) {

	public enum Need {

		EXPIRING, CONSENT

	}

}
