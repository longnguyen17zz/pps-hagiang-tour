package vn.hagiang.cms.dto;

import java.util.Set;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import vn.hagiang.cms.domain.CmsRole;

public record NewUserForm(
		@NotBlank(message = "Nhập email.") @Email(message = "Email không đúng định dạng.")
		@Size(max = 254, message = "Email quá dài.") String email,
		@NotEmpty(message = "Chọn ít nhất một vai trò.") Set<CmsRole> roles) {
}
