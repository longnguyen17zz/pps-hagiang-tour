package vn.hagiang.cms.dto;

import java.util.Set;

import jakarta.validation.constraints.NotEmpty;

import vn.hagiang.cms.domain.CmsRole;

public record UserAccessForm(@NotEmpty(message = "Chọn ít nhất một vai trò.") Set<CmsRole> roles, boolean active) {
}
