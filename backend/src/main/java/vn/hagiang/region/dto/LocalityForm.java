package vn.hagiang.region.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record LocalityForm(
		@NotNull(message = "Nhập tên tiếng Việt.") @Size(max = 200, message = "Tên quá dài.") String nameVi,
		@NotNull(message = "Nhập tên tiếng Anh.") @Size(max = 200, message = "Tên quá dài.") String nameEn,
		Double lat, Double lng,
		@PositiveOrZero(message = "Km không được âm.") @Max(value = 1000, message = "Km trên cung Loop quá lớn.") Integer loopKm) {
}
