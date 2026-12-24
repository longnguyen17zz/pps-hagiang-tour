package vn.hagiang.content.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;

import vn.hagiang.content.domain.Codes.SourceType;

public record SourceForm(@NotNull(message = "Chọn loại nguồn.") SourceType type,
		@NotNull(message = "Nhập tên nguồn.") @Size(max = 300, message = "Tên nguồn quá dài.") String title,
		@Pattern(regexp = "(?i)https?://\\S+", message = "Link phải bắt đầu bằng http:// hoặc https://.")
		@Size(max = 2000, message = "Link quá dài.") String url,
		@Size(max = 200, message = "Tên người thu thập quá dài.") String collectedBy,
		@DateTimeFormat(iso = ISO.DATE) LocalDate collectedAt,
		@Size(max = 2000, message = "Ghi chú quá dài.") String rightsNote) {
}
