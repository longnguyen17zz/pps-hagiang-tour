package vn.hagiang.content.dto;

import java.util.UUID;

import vn.hagiang.content.domain.Codes.Kind;
import vn.hagiang.content.domain.Codes.Status;

public record ContentFilter(String q, Kind kind, Status status, UUID region, Boolean mine, Boolean untranslated) {

	/** Unticked boxes are not sent at all; a primitive would make that a binding error. */
	public ContentFilter {
		mine = mine != null && mine;
		untranslated = untranslated != null && untranslated;
	}

}
