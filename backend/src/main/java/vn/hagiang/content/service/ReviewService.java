package vn.hagiang.content.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import vn.hagiang.cms.domain.CmsNotFoundException;
import vn.hagiang.cms.domain.CmsPrincipal;
import vn.hagiang.cms.domain.CmsRuleException;
import vn.hagiang.cms.service.AuditService;
import vn.hagiang.common.PublicDataChanged;
import vn.hagiang.content.domain.Codes.Status;
import vn.hagiang.content.domain.ContentDraft;
import vn.hagiang.content.dto.BatchResult;
import vn.hagiang.content.dto.Change;
import vn.hagiang.content.dto.ContentItem;
import vn.hagiang.content.dto.Pick;
import vn.hagiang.content.dto.ReviewRow;
import vn.hagiang.content.repository.ContentRepository;

/**
 * UC-04 and UC-05: the only code that changes which content the public sees. Rights of photos,
 * sources and regions are changed in their own services. All of them report it (UC-40).
 */
@Service
public class ReviewService {

	public static final int PAGE_SIZE = 50;

	private static final int MAX_REASON = 2_000;

	private final ContentRepository contents;

	private final ContentService drafts;

	private final DraftComparer comparer;

	private final AuditService audit;

	private final ApplicationEventPublisher events;

	private final TransactionTemplate transaction;

	ReviewService(ContentRepository contents, ContentService drafts, DraftComparer comparer, AuditService audit,
			ApplicationEventPublisher events, TransactionTemplate transaction) {
		this.contents = contents;
		this.drafts = drafts;
		this.comparer = comparer;
		this.audit = audit;
		this.events = events;
		this.transaction = transaction;
	}

	/** One row more than a page, so the caller can tell whether another page follows. */
	public List<ReviewRow> queue(int page) {
		return contents.findQueue(PAGE_SIZE + 1, page * PAGE_SIZE);
	}

	/** What a submitted edit changes on the public page. Empty for an item that is not public. */
	public List<Change> changes(ContentItem item) {
		return contents.findPublicRevision(item.id())
			.map(live -> comparer.compare(live.snapshot(), contents.latestRevision(item.id()).snapshot())).orElse(List.of());
	}

	/** FR-CMS-02, UC-04. */
	@Transactional
	public void publish(CmsPrincipal actor, UUID id, int version) {
		publish(actor, id, version, null);
	}

	/** FR-CMS-02, UC-04 A6: each item on its own, so one that is refused does not hold up the rest. */
	public BatchResult publishAll(CmsPrincipal actor, List<Pick> picks) {
		UUID batch = UUID.randomUUID();
		int published = 0;
		List<String> refused = new ArrayList<>();
		for (Pick pick : picks.stream().distinct().toList()) {
			try {
				transaction.executeWithoutResult(status -> publish(actor, pick.id(), pick.version(), batch));
				published++;
			}
			catch (CmsNotFoundException ex) {
				refused.add("Một bài đã bị xóa.");
			}
			catch (CmsRuleException ex) {
				refused.add(drafts.latestDraft(drafts.get(pick.id())).title() + ": " + ex.getMessage());
			}
		}
		return new BatchResult(published, refused);
	}

	/** UC-04 A4. For an edit of a public item, the public version stays and the edit is kept. */
	@Transactional
	public void reject(CmsPrincipal actor, UUID id, int version, String reason) {
		ContentItem item = lockPending(id, version);
		checkReason(reason);
		UUID submitter = contents.decideReview(id, false, actor.id(), reason, null);
		if (item.status() == Status.IN_REVIEW) {
			contents.updateStatus(id, Status.DRAFT);
		}
		audit.record(actor.id(), "CONTENT_REJECTED", ContentService.ENTITY, id, null,
				Map.of("version", version, "submitted_by", submitter, "reason", reason));
	}

	/** FR-CMS-02, UC-05 step 2, A3, A4. */
	@Transactional
	public void unpublish(CmsPrincipal actor, UUID id, String reason) {
		ContentItem item = drafts.lock(id);
		if (item.status() != Status.PUBLISHED) {
			throw new CmsRuleException("Bài không còn publish. Trạng thái hiện tại: " + item.status().label() + ".");
		}
		checkReason(reason);
		contents.cancelReview(id);
		contents.keepAddresses(id);
		contents.archive(id);
		audit.record(actor.id(), "CONTENT_UNPUBLISHED", ContentService.ENTITY, id, Map.of("status", item.status()),
				Map.of("status", Status.ARCHIVED, "reason", reason));
		events.publishEvent(new PublicDataChanged());
	}

	/**
	 * UC-05 step 3, A1: saves an old version again as the newest one. It still has
	 * to pass review; a public item keeps its public version until then.
	 * @param current the newest version the person was shown
	 * @return what had to be left out because it no longer exists
	 */
	@Transactional
	public List<String> restore(CmsPrincipal actor, UUID id, int current, int from) {
		ContentItem item = drafts.lock(id);
		if (item.pending()) {
			throw new CmsRuleException("Bài đang chờ duyệt, hãy duyệt, trả lại hoặc rút lại trước khi khôi phục.");
		}
		checkVersion(item, current);
		ContentDraft draft = drafts.draftOf(item, from);
		List<String> lost = dropMissing(draft);
		if (item.status() == Status.ARCHIVED) {
			contents.updateStatus(id, Status.DRAFT);
		}
		int next = drafts.saveVersion(actor, drafts.get(id), draft);
		audit.record(actor.id(), "CONTENT_RESTORED", ContentService.ENTITY, id,
				Map.of("status", item.status(), "version", item.version()), Map.of("version", next, "restored_from", from));
		return lost;
	}

	private void publish(CmsPrincipal actor, UUID id, int version, UUID batch) {
		ContentItem item = lockPending(id, version);
		ContentDraft draft = drafts.latestDraft(item);
		List<String> missing = drafts.missingForPublish(draft);
		if (!missing.isEmpty()) {
			throw new CmsRuleException(String.join(" ", missing));
		}
		// Checked again: another item may have taken the address since this was saved.
		drafts.prepare(id, item.kind(), draft);
		if (item.status() == Status.PUBLISHED) {
			contents.keepAddresses(id);
		}
		drafts.write(id, item.kind(), draft);
		contents.dropRedirectsFromLiveAddresses(id);
		contents.markPublished(id, actor.id());
		UUID submitter = contents.decideReview(id, true, actor.id(), null, batch);
		audit.record(actor.id(), "CONTENT_PUBLISHED", ContentService.ENTITY, id, Map.of("status", item.status()),
				Map.of("status", Status.PUBLISHED, "version", version, "submitted_by", submitter));
		events.publishEvent(new PublicDataChanged());
	}

	/** UC-04 A3. The version is what the reviewer looked at. */
	private ContentItem lockPending(UUID id, int version) {
		ContentItem item = drafts.lock(id);
		if (!item.pending()) {
			throw new CmsRuleException("Bài không còn chờ duyệt. Trạng thái hiện tại: " + item.status().label() + ".");
		}
		checkVersion(item, version);
		return item;
	}

	private static void checkVersion(ContentItem item, int version) {
		if (item.version() != version) {
			throw new CmsRuleException("Bài đã có bản mới hơn bản bạn đang xem. Xem lại rồi thao tác lại.");
		}
	}

	private static void checkReason(String reason) {
		if (reason == null) {
			throw new CmsRuleException("Nhập lý do.");
		}
		if (reason.length() > MAX_REASON) {
			throw new CmsRuleException("Lý do quá dài, tối đa " + MAX_REASON + " ký tự.");
		}
	}

	private List<String> dropMissing(ContentDraft draft) {
		Set<UUID> ids = new HashSet<>(draft.sourceIds);
		draft.photos.forEach(p -> ids.add(p.mediaId));
		if (draft.localityId != null) {
			ids.add(draft.localityId);
		}
		if (draft.itinerary != null) {
			draft.itinerary.days.forEach(d -> d.stops.stream().filter(s -> s.placeId != null).forEach(s -> ids.add(s.placeId)));
		}
		Set<UUID> found = contents.findNames(ids).keySet();
		List<String> lost = new ArrayList<>();
		if (draft.sourceIds.removeIf(source -> !found.contains(source))) {
			lost.add("Có nguồn đã bị xóa nên không còn gắn vào bài.");
		}
		if (draft.photos.removeIf(photo -> !found.contains(photo.mediaId))) {
			lost.add("Có ảnh đã bị xóa nên không còn gắn vào bài.");
		}
		if (draft.localityId != null && !found.contains(draft.localityId)) {
			draft.localityId = null;
			lost.add("Làng của bài đã bị xóa.");
		}
		if (draft.itinerary != null) {
			for (ContentDraft.Day day : draft.itinerary.days) {
				for (ContentDraft.Stop stop : day.stops) {
					if (stop.placeId != null && !found.contains(stop.placeId)) {
						stop.placeId = null;
						stop.noteVi = stop.noteVi == null && stop.noteEn == null ? "(địa điểm đã bị xóa)" : stop.noteVi;
						lost.add("Ngày " + (draft.itinerary.days.indexOf(day) + 1) + " có điểm dừng mà địa điểm đã bị xóa.");
					}
				}
			}
		}
		return lost;
	}

}
