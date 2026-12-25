package vn.hagiang.content.service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.hagiang.cms.domain.CmsNotFoundException;
import vn.hagiang.cms.domain.CmsPrincipal;
import vn.hagiang.cms.domain.CmsRuleException;
import vn.hagiang.cms.service.AuditService;
import vn.hagiang.common.PublicDataChanged;
import vn.hagiang.content.domain.Codes.SourceType;
import vn.hagiang.content.dto.SourceForm;
import vn.hagiang.content.dto.SourceRow;
import vn.hagiang.content.dto.Usage;
import vn.hagiang.content.repository.ContentRepository;
import vn.hagiang.content.repository.SourceRepository;

/** FR-CMS-09, UC-25. The audit log keeps ids and types only: collectedBy is a person's name. */
@Service
public class SourceService {

	public static final int PAGE_SIZE = 50;

	private static final String ENTITY = "source";

	private final SourceRepository sources;

	private final ContentRepository contents;

	private final AuditService audit;

	private final ApplicationEventPublisher events;

	SourceService(SourceRepository sources, ContentRepository contents, AuditService audit, ApplicationEventPublisher events) {
		this.sources = sources;
		this.contents = contents;
		this.audit = audit;
		this.events = events;
	}

	public List<SourceRow> search(String q, int page) {
		return sources.search(q, PAGE_SIZE + 1, page * PAGE_SIZE);
	}

	/** For the picker in the content form. */
	public List<SourceRow> all() {
		return sources.search(null, 2_000, 0);
	}

	public SourceForm get(UUID id) {
		return sources.find(id).orElseThrow(CmsNotFoundException::new);
	}

	/** An old version may name sources that are gone by now; those are left out. */
	public List<SourceForm> get(Collection<UUID> ids) {
		return ids.stream().map(sources::find).flatMap(Optional::stream).toList();
	}

	public List<Usage> usages(UUID id) {
		return contents.findUsages(id);
	}

	@Transactional
	public UUID create(CmsPrincipal actor, SourceForm form) {
		check(form);
		UUID id = sources.insert(form);
		audit.record(actor.id(), "SOURCE_CREATED", ENTITY, id, null, summary(form));
		return id;
	}

	@Transactional
	public void update(CmsPrincipal actor, UUID id, SourceForm form) {
		check(form);
		SourceForm before = get(id);
		sources.update(id, form);
		audit.record(actor.id(), "SOURCE_CHANGED", ENTITY, id, summary(before), summary(form));
		events.publishEvent(new PublicDataChanged());
	}

	/** UC-25 A2. */
	@Transactional
	public void delete(CmsPrincipal actor, UUID id) {
		SourceForm before = get(id);
		List<Usage> usages = usages(id);
		if (!usages.isEmpty()) {
			throw new CmsRuleException(ContentService.inUse(usages));
		}
		try {
			sources.delete(id);
		}
		catch (DataIntegrityViolationException ex) {
			throw new CmsRuleException("Nguồn vừa được gắn vào một bài, không xóa được.");
		}
		audit.record(actor.id(), "SOURCE_DELETED", ENTITY, id, summary(before), null);
	}

	private static void check(SourceForm form) {
		if (form.type() == SourceType.WEB && form.url() == null) {
			throw new CmsRuleException("Nguồn loại trang web cần có link.");
		}
	}

	private static Map<String, Object> summary(SourceForm form) {
		return Map.of("type", form.type(), "title", form.title());
	}

}
