package vn.hagiang.media.dto;

import java.time.LocalDate;
import java.util.UUID;

import vn.hagiang.media.domain.ConsentStatus;

/** used: attached to an item, in the live tables. The license is valid through licenseExpiresAt. */
public record MediaRow(UUID id, String storageKey, int width, int height, String author, String license, String sourceUrl,
		LocalDate licenseExpiresAt, boolean showsPeople, ConsentStatus consentStatus, String consentRef, boolean used) {

	public boolean expired(LocalDate today) {
		return licenseExpiresAt != null && licenseExpiresAt.isBefore(today);
	}

}
