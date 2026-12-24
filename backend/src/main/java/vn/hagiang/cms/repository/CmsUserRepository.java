package vn.hagiang.cms.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import vn.hagiang.cms.domain.CmsRole;
import vn.hagiang.cms.domain.CmsUser;

@Repository
public class CmsUserRepository {

	private final JdbcClient jdbc;

	CmsUserRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	public List<CmsUser> findAll() {
		return jdbc.sql("select * from cms_user order by is_active desc, lower(email)").query(CmsUserRepository::map).list();
	}

	public Optional<CmsUser> findById(UUID id) {
		return jdbc.sql("select * from cms_user where id = ?").param(id).query(CmsUserRepository::map).optional();
	}

	public Optional<CmsUser> findByEmail(String email) {
		return jdbc.sql("select * from cms_user where lower(email) = lower(?)").param(email).query(CmsUserRepository::map).optional();
	}

	/**
	 * Admins who can sign in. Locks the rows, so two admins removing each other
	 * at the same moment cannot leave the CMS without one.
	 */
	public List<UUID> lockUsableAdmins() {
		return jdbc.sql("""
				select id from cms_user
				where is_active and 'ADMIN' = any (roles) and password_hash <> ?
				order by id for update""").param(CmsUser.NO_PASSWORD).query(UUID.class).list();
	}

	/** Empty when the email is already taken. */
	public Optional<UUID> insert(String email, String passwordHash, Set<CmsRole> roles) {
		return jdbc.sql("""
				insert into cms_user (email, password_hash, roles) values (?, ?, cast(? as text[]))
				on conflict (lower(email)) do nothing returning id""")
			.params(email, passwordHash, toArray(roles)).query(UUID.class).optional();
	}

	public void updateAccess(UUID id, Set<CmsRole> roles, boolean active) {
		jdbc.sql("update cms_user set roles = cast(? as text[]), is_active = ? where id = ?").params(toArray(roles), active, id)
			.update();
	}

	public void updatePassword(UUID id, String passwordHash) {
		jdbc.sql("update cms_user set password_hash = ? where id = ?").params(passwordHash, id).update();
	}

	public void touchLastLogin(UUID id) {
		jdbc.sql("update cms_user set last_login_at = now() where id = ?").param(id).update();
	}

	private static String toArray(Set<CmsRole> roles) {
		return roles.stream().map(CmsRole::name).sorted().collect(Collectors.joining(",", "{", "}"));
	}

	private static CmsUser map(ResultSet rs, int row) throws SQLException {
		Set<CmsRole> roles = Arrays.stream((String[]) rs.getArray("roles").getArray()).map(CmsRole::valueOf)
			.collect(Collectors.toUnmodifiableSet());
		return new CmsUser(rs.getObject("id", UUID.class), rs.getString("email"), rs.getString("password_hash"), roles,
				rs.getBoolean("is_active"), rs.getObject("last_login_at", OffsetDateTime.class));
	}

}
