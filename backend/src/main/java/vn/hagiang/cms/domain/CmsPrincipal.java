package vn.hagiang.cms.domain;

import java.io.Serializable;
import java.security.Principal;
import java.util.Set;
import java.util.UUID;

/** Who is signed in to the CMS. Kept in the Redis session, so it holds no password hash. */
public record CmsPrincipal(UUID id, String email, Set<CmsRole> roles, String stamp) implements Principal, Serializable {

	public static CmsPrincipal of(CmsUser user) {
		return new CmsPrincipal(user.id(), user.email(), Set.copyOf(user.roles()), user.stamp());
	}

	public boolean has(String role) {
		return roles.contains(CmsRole.valueOf(role));
	}

	@Override
	public String getName() {
		return id.toString();
	}

}
