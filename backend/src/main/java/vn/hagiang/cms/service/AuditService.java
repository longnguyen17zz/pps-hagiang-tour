package vn.hagiang.cms.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.json.JsonMapper;

import vn.hagiang.cms.dto.AuditEntry;
import vn.hagiang.cms.dto.AuditFilter;
import vn.hagiang.cms.repository.AuditRepository;

@Service
public class AuditService {

	public static final int PAGE_SIZE = 50;

	private final AuditRepository audits;

	private final JsonMapper json;

	AuditService(AuditRepository audits, JsonMapper json) {
		this.audits = audits;
		this.json = json;
	}

	/**
	 * FR-CMS-03: written in the same transaction as the change it describes.
	 * Never pass passwords, tokens or email addresses.
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public void record(UUID actorId, String action, String entity, UUID entityId, Map<String, ?> before, Map<String, ?> after) {
		audits.insert(actorId, action, entity, entityId, toJson(before), toJson(after));
	}

	/** UC-28: one row more than a page, so the caller can tell whether another page follows. */
	public List<AuditEntry> find(AuditFilter filter, int page) {
		return audits.find(filter, PAGE_SIZE + 1, page * PAGE_SIZE);
	}

	public List<String> actions() {
		return audits.findActions();
	}

	private String toJson(Map<String, ?> value) {
		return value == null ? null : json.writeValueAsString(value);
	}

}
