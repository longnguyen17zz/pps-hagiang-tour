package vn.hagiang.media.domain;

import java.util.UUID;

import vn.hagiang.cms.domain.CmsRuleException;

/** UC-24 A4: the same file was uploaded before. */
public class DuplicatePhotoException extends CmsRuleException {

	private final UUID existing;

	public DuplicatePhotoException(UUID existing) {
		super("Ảnh này đã có trong thư viện, hãy dùng lại ảnh cũ.");
		this.existing = existing;
	}

	public UUID existing() {
		return existing;
	}

}
