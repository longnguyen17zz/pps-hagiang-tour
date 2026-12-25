package vn.hagiang.media.dto;

import java.time.LocalDate;
import java.util.UUID;

import vn.hagiang.media.domain.ConsentStatus;

/** live: shown by a published item. The license is valid through licenseExpiresAt. */
public record MediaRow(UUID id, String storageKey, int width, int height, String author, String license, String sourceUrl,
		LocalDate licenseExpiresAt, boolean showsPeople, ConsentStatus consentStatus, String consentRef,
		int version, boolean live) {

	public boolean expired(LocalDate today) {
		return licenseExpiresAt != null && licenseExpiresAt.isBefore(today);
	}

}
