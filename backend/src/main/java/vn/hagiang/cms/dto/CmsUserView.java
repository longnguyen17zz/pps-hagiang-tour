package vn.hagiang.cms.dto;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import vn.hagiang.cms.domain.CmsRole;
import vn.hagiang.cms.domain.CmsUser;

public record CmsUserView(UUID id, String email, List<CmsRole> roles, boolean active, boolean passwordSet,
		ZonedDateTime lastLogin) {

	public static CmsUserView of(CmsUser user) {
		return new CmsUserView(user.id(), user.email(), user.roles().stream().sorted().toList(), user.active(),
				user.hasPassword(), user.lastLoginAt() == null ? null
						: user.lastLoginAt().atZoneSameInstant(ZoneId.of("Asia/Ho_Chi_Minh")));
	}

}
