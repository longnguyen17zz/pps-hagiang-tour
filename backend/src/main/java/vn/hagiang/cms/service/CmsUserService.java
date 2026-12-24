package vn.hagiang.cms.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.hagiang.cms.domain.CmsPrincipal;
import vn.hagiang.cms.domain.CmsRole;
import vn.hagiang.cms.domain.CmsRuleException;
import vn.hagiang.cms.domain.CmsUser;
import vn.hagiang.cms.repository.CmsUserRepository;
import vn.hagiang.cms.repository.LoginThrottle;
import vn.hagiang.cms.repository.PasswordLinkStore;

@Service
public class CmsUserService {

	private static final String ENTITY = "cms_user";

	private final CmsUserRepository users;

	private final PasswordLinkStore links;

	private final LoginThrottle throttle;

	private final PasswordEncoder encoder;

	private final AuditService audit;

	CmsUserService(CmsUserRepository users, PasswordLinkStore links, LoginThrottle throttle, PasswordEncoder encoder,
			AuditService audit) {
		this.users = users;
		this.links = links;
		this.throttle = throttle;
		this.encoder = encoder;
		this.audit = audit;
	}

	public List<CmsUser> findAll() {
		return users.findAll();
	}

	public Optional<CmsUser> find(UUID id) {
		return users.findById(id);
	}

	/** FR-CMS-08, UC-21: the new account cannot sign in until its owner sets a password. */
	@Transactional
	public UUID create(CmsPrincipal actor, String email, Set<CmsRole> roles) {
		UUID id = users.insert(email.strip(), CmsUser.NO_PASSWORD, roles)
			.orElseThrow(() -> new CmsRuleException("Email này đã có tài khoản."));
		audit.record(actor.id(), "USER_CREATED", ENTITY, id, null, access(roles, true));
		return id;
	}

	/** FR-CMS-08, UC-21 A4, A5. */
	@Transactional
	public void updateAccess(CmsPrincipal actor, UUID id, Set<CmsRole> roles, boolean active) {
		List<UUID> admins = users.lockUsableAdmins();
		CmsUser user = users.findById(id).orElseThrow(() -> new CmsRuleException("Tài khoản không tồn tại."));
		if (!active && actor.id().equals(id)) {
			throw new CmsRuleException("Bạn không thể tự khóa tài khoản của mình.");
		}
		if (admins.equals(List.of(id)) && !(active && roles.contains(CmsRole.ADMIN))) {
			throw new CmsRuleException("Đây là ADMIN cuối cùng, không thể khóa hoặc bỏ quyền ADMIN.");
		}
		if (user.active() == active && user.roles().equals(roles)) {
			return;
		}
		users.updateAccess(id, roles, active);
		audit.record(actor.id(), "USER_ACCESS_CHANGED", ENTITY, id, access(user.roles(), user.active()), access(roles, active));
		if (!active) {
			links.revoke(id);
		}
	}

	/** UC-21 A2: replaces any earlier link. */
	@Transactional
	public String issuePasswordLink(CmsPrincipal actor, UUID id) {
		CmsUser user = users.findById(id).filter(CmsUser::active)
			.orElseThrow(() -> new CmsRuleException("Tài khoản không tồn tại hoặc đang bị khóa."));
		audit.record(actor.id(), "PASSWORD_LINK_ISSUED", ENTITY, user.id(), null, null);
		return links.issue(user.id());
	}

	public boolean isUsableLink(String link) {
		return links.findUser(link).flatMap(users::findById).filter(CmsUser::active).isPresent();
	}

	/** UC-21 A3: a link works once. The rule check comes first, so a weak password does not use it up. */
	@Transactional
	public void setPassword(String link, String password) {
		checkPassword(password);
		CmsUser user = links.findUser(link).flatMap(users::findById).filter(CmsUser::active)
			.filter(u -> links.consume(link))
			.orElseThrow(() -> new CmsRuleException("Liên kết đã dùng hoặc hết hạn. Hãy xin ADMIN liên kết mới."));
		users.updatePassword(user.id(), encoder.encode(password));
		audit.record(user.id(), "PASSWORD_SET", ENTITY, user.id(), null, null);
		throttle.reset(user.email());
	}

	/** First start only: does nothing once an admin who can sign in exists. */
	@Transactional
	public boolean createFirstAdmin(String email, String password) {
		if (!users.lockUsableAdmins().isEmpty()) {
			return false;
		}
		checkPassword(password);
		Set<CmsRole> roles = Set.of(CmsRole.ADMIN);
		Optional<UUID> id = users.insert(email.strip(), encoder.encode(password), roles);
		id.ifPresent(i -> audit.record(null, "USER_CREATED", ENTITY, i, null, access(roles, true)));
		return id.isPresent();
	}

	@Transactional
	public void recordLogin(CmsUser user) {
		users.touchLastLogin(user.id());
		audit.record(user.id(), "LOGIN", ENTITY, user.id(), null, null);
	}

	@Transactional
	public void recordLockout(CmsUser user) {
		audit.record(null, "LOGIN_LOCKED", ENTITY, user.id(), null, null);
	}

	/** D-18. BCrypt reads only the first 72 bytes, so longer passwords are refused rather than cut. */
	private static void checkPassword(String password) {
		if (password.codePointCount(0, password.length()) < 12) {
			throw new CmsRuleException("Mật khẩu cần ít nhất 12 ký tự.");
		}
		if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new CmsRuleException("Mật khẩu quá dài.");
		}
	}

	private static Map<String, Object> access(Set<CmsRole> roles, boolean active) {
		return Map.of("roles", new TreeSet<>(roles), "is_active", active);
	}

}
