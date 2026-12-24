package vn.hagiang.content.dto;

import java.util.UUID;

/** One ticked row of the review queue: the item and the version the reviewer was shown. */
public record Pick(UUID id, int version) {

	/** Spring calls this to read "id:version" from a form. */
	public static Pick valueOf(String text) {
		String[] parts = text.split(":", 2);
		return new Pick(UUID.fromString(parts[0]), Integer.parseInt(parts[1]));
	}

}
