package vn.hagiang.media.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;

import vn.hagiang.media.domain.ConsentStatus;

/** consentRef is a file number kept elsewhere; the papers themselves are never stored here. */
public record MediaForm(@NotNull(message = "Nhập tác giả.") @Size(max = 200, message = "Tên tác giả quá dài.") String author,
		@NotNull(message = "Nhập giấy phép sử dụng.") @Size(max = 300, message = "Giấy phép quá dài.") String license,
		@Pattern(regexp = "(?i)https?://\\S+", message = "Link gốc phải bắt đầu bằng http:// hoặc https://.")
		@Size(max = 2000, message = "Link gốc quá dài.") String sourceUrl,
		@DateTimeFormat(iso = ISO.DATE) LocalDate licenseExpiresAt,
		@NotNull(message = "Chọn ảnh có người hay không.") Boolean showsPeople,
		@Size(max = 200, message = "Mã hồ sơ quá dài.") String consentRef) {

	public ConsentStatus consentStatus() {
		return !showsPeople ? ConsentStatus.NOT_NEEDED : consentRef == null ? ConsentStatus.MISSING : ConsentStatus.OBTAINED;
	}

}
