package vn.hagiang.content.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import vn.hagiang.content.domain.Codes.Kind;
import vn.hagiang.content.domain.Codes.Status;

/** pending: a review is open, so the item cannot be edited until it is withdrawn or decided. */
public record ContentItem(UUID id, Kind kind, Status status, int version, UUID createdBy, OffsetDateTime publishedAt,
		boolean pending) {

	public boolean editable() {
		return !pending && status != Status.ARCHIVED && status != Status.IN_REVIEW;
	}

	public boolean everPublished() {
		return publishedAt != null;
	}

}
