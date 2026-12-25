package vn.hagiang.content.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.json.JsonMapper;

import vn.hagiang.cms.domain.CmsNotFoundException;
import vn.hagiang.cms.domain.CmsPrincipal;
import vn.hagiang.cms.domain.CmsRole;
import vn.hagiang.cms.domain.CmsRuleException;
import vn.hagiang.cms.service.AuditService;
import vn.hagiang.content.domain.Codes.Kind;
import vn.hagiang.content.domain.Codes.Status;
import vn.hagiang.content.domain.ContentDraft;
import vn.hagiang.content.domain.ContentDraft.Text;
import vn.hagiang.content.domain.DraftRejectedException;
import vn.hagiang.content.domain.Slugs;
import vn.hagiang.content.dto.ContentFilter;
import vn.hagiang.content.dto.ContentItem;
import vn.hagiang.content.dto.ContentRow;
import vn.hagiang.content.dto.Option;
import vn.hagiang.content.dto.OverdueRow;
import vn.hagiang.content.dto.Usage;
import vn.hagiang.content.dto.VersionRow;
import vn.hagiang.content.repository.ContentRepository;
import vn.hagiang.content.repository.ContentRepository.Revision;
import vn.hagiang.content.repository.DraftWriter;
import vn.hagiang.content.repository.SourceRepository;
import vn.hagiang.media.dto.MediaRow;
import vn.hagiang.media.repository.MediaRepository;

@Service
public class ContentService {

	public static final int PAGE_SIZE = 50;

	static final String ENTITY = "content_item";

	private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

	private final ContentRepository contents;

	private final DraftWriter writer;

	private final SourceRepository sources;

	private final MediaRepository media;

	private final RouteFileParser routeFiles;

	private final AuditService audit;

	private final JsonMapper json;

	ContentService(ContentRepository contents, DraftWriter writer, SourceRepository sources, MediaRepository media,
			RouteFileParser routeFiles, AuditService audit, JsonMapper json) {
		this.contents = contents;
		this.writer = writer;
		this.sources = sources;
		this.media = media;
		this.routeFiles = routeFiles;
		this.audit = audit;
		this.json = json;
	}

	/** FR-CMS-10, UC-22: one row more than a page, so the caller can tell whether another page follows. */
	public List<ContentRow> search(ContentFilter filter, CmsPrincipal me, int page) {
		return contents.search(filter, me.id(), PAGE_SIZE + 1, page * PAGE_SIZE);
	}

	public ContentItem get(UUID id) {
		return contents.find(id).orElseThrow(CmsNotFoundException::new);
	}

	/** What an editor sees: the latest saved version, published or not. */
	public ContentDraft latestDraft(ContentItem item) {
		return read(contents.latestRevision(item.id()));
	}

	/** UC-05 step 3: any saved version. */
	public ContentDraft draftOf(ContentItem item, int version) {
		return read(contents.findRevision(item.id(), version).orElseThrow(CmsNotFoundException::new));
	}

	public List<VersionRow> versions(ContentItem item) {
		return contents.findVersions(item.id());
	}

	/** UC-04 A4: the reason to show the editor, if the last request was turned down. */
	public Optional<String> rejection(ContentItem item) {
		return item.pending() ? Optional.empty() : contents.findRejection(item.id());
	}

	/** True when a published item has edits the public cannot see yet. */
	public boolean hasUnpublishedEdits(ContentItem item) {
		return item.status() == Status.PUBLISHED && contents.latestRevision(item.id()).createdAt().isAfter(item.publishedAt());
	}

	public List<Option> placeOptions() {
		return contents.findPlaceOptions();
	}

	/** FR-CMS-01, UC-03. */
	@Transactional
	public UUID create(CmsPrincipal actor, Kind kind, ContentDraft draft) {
		prepare(null, kind, draft);
		UUID id = contents.insert(kind, actor.id());
		contents.insertRevision(id, 0, json.writeValueAsString(draft), actor.id());
		write(id, kind, draft);
		audit.record(actor.id(), "CONTENT_CREATED", ENTITY, id, null, Map.of("kind", kind, "title", draft.title()));
		return id;
	}

	/**
	 * FR-CMS-01, UC-03 A1, A2. For a published item only a new revision is stored;
	 * the tables the public reads stay as they are until a publisher approves.
	 */
	@Transactional
	public void save(CmsPrincipal actor, UUID id, int version, ContentDraft draft) {
		ContentItem item = lockForEdit(id, version);
		draft.normalize(item.kind());
		if (draft.itinerary != null) {
			draft.itinerary.path = read(contents.latestRevision(id)).itinerary.path;
		}
		store(actor, item, draft);
	}

	/** UC-23 step 5. A null file removes the route. */
	@Transactional
	public void saveRoute(CmsPrincipal actor, UUID id, int version, byte[] file) {
		ContentItem item = lockForEdit(id, version);
		if (item.kind() != Kind.ITINERARY) {
			throw new CmsNotFoundException();
		}
		ContentDraft draft = read(contents.latestRevision(id));
		draft.itinerary.path = file == null ? null : routeFiles.parse(file);
		store(actor, item, draft);
	}

	/** Things worth telling the editor that do not stop saving: UC-23 A2, A3. */
	public List<String> warnings(ContentDraft draft) {
		List<String> warnings = new ArrayList<>(DraftValidator.warnings(draft));
		if (draft.itinerary != null) {
			List<UUID> places = draft.itinerary.days.stream().flatMap(d -> d.stops.stream()).map(s -> s.placeId)
				.filter(Objects::nonNull).distinct().toList();
			List<String> hidden = contents.findUnpublishedTitles(places);
			if (!hidden.isEmpty()) {
				warnings.add("Địa điểm chưa publish sẽ không có liên kết trên trang công khai: " + String.join(", ", hidden) + ".");
			}
		}
		return warnings;
	}

	/** FR-CMS-02: shown before sending for review, and enforced again when publishing. */
	public List<String> missingForPublish(ContentDraft draft) {
		return PublishRules.missing(draft, sources.findTypes(draft.sourceIds), photos(draft), LocalDate.now(VIETNAM));
	}

	/** The library entries of a draft's photos. Deleted ones are missing from the result. */
	public Map<UUID, MediaRow> photos(ContentDraft draft) {
		return media.findAll(draft.photos.stream().map(p -> p.mediaId).toList()).stream()
			.collect(Collectors.toMap(MediaRow::id, m -> m));
	}

	/** FR-CMS-04, UC-27 A1: only a reminder, nothing is taken down (D-12). */
	public List<OverdueRow> overdue() {
		return contents.findOverdue(LocalDate.now(VIETNAM), 100);
	}

	/** UC-03 step 6. The version is what the editor looked at, so nobody submits edits they have not seen. */
	@Transactional
	public void submit(CmsPrincipal actor, UUID id, int version) {
		ContentItem item = lockForEdit(id, version);
		if (item.status() == Status.PUBLISHED && !hasUnpublishedEdits(item)) {
			throw new CmsRuleException("Bài đang publish chưa có thay đổi nào để gửi duyệt.");
		}
		contents.insertReview(id, actor.id());
		if (item.status() == Status.DRAFT) {
			contents.updateStatus(id, Status.IN_REVIEW);
		}
		audit.record(actor.id(), "CONTENT_SUBMITTED", ENTITY, id, null, Map.of("version", version));
	}

	/** UC-03 A3. */
	@Transactional
	public void withdraw(CmsPrincipal actor, UUID id) {
		ContentItem item = lock(id);
		if (!item.pending()) {
			throw new CmsRuleException("Bài không còn chờ duyệt.");
		}
		contents.cancelReview(id);
		if (item.status() == Status.IN_REVIEW) {
			contents.updateStatus(id, Status.DRAFT);
		}
		audit.record(actor.id(), "CONTENT_WITHDRAWN", ENTITY, id, null, Map.of("version", item.version()));
	}

	/**
	 * FR-CMS-11, UC-29: deletes a draft that was never public, archives one that was.
	 * @return true when the item is gone for good
	 */
	@Transactional
	public boolean remove(CmsPrincipal actor, UUID id) {
		ContentItem item = lock(id);
		if (item.pending()) {
			throw new CmsRuleException("Bài đang chờ duyệt, hãy rút lại trước.");
		}
		if (item.status() != Status.DRAFT) {
			throw new CmsRuleException(item.status() == Status.PUBLISHED ? "Bài đang publish, hãy unpublish trước."
					: "Bài đã ở trạng thái lưu trữ.");
		}
		if (!actor.id().equals(item.createdBy()) && !actor.roles().contains(CmsRole.PUBLISHER)) {
			throw new CmsRuleException("Bạn chỉ xóa được bản nháp do mình tạo.");
		}
		List<Usage> usages = contents.findUsages(id);
		if (!usages.isEmpty()) {
			throw new CmsRuleException(inUse(usages));
		}
		if (item.everPublished()) {
			contents.archive(id);
			audit.record(actor.id(), "CONTENT_ARCHIVED", ENTITY, id, Map.of("status", item.status()), Map.of("status", Status.ARCHIVED));
			return false;
		}
		ContentDraft last = read(contents.latestRevision(id));
		audit.record(actor.id(), "CONTENT_DELETED", ENTITY, id, Map.of("kind", item.kind(), "draft", last), null);
		contents.delete(id);
		return true;
	}

	public List<Usage> usages(UUID target) {
		return contents.findUsages(target);
	}

	public static String inUse(List<Usage> usages) {
		return "Đang được dùng ở: " + String.join(", ", usages.stream().map(Usage::title).toList()) + ".";
	}

	ContentItem lock(UUID id) {
		return contents.lock(id).orElseThrow(CmsNotFoundException::new);
	}

	private ContentItem lockForEdit(UUID id, int version) {
		ContentItem item = lock(id);
		if (item.version() != version) {
			Revision last = contents.latestRevision(id);
			throw new DraftRejectedException(List.of(last.author() + " đã lưu bài này lúc "
					+ last.createdAt().atZoneSameInstant(VIETNAM).format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"))
					+ ". Nội dung bạn nhập vẫn còn ở đây nhưng chưa được lưu. Mở bản mới nhất ở tab khác rồi chép phần của bạn sang."));
		}
		if (!item.editable()) {
			throw new DraftRejectedException(List.of(item.pending() ? "Bài đang chờ duyệt, hãy rút lại trước khi sửa."
					: "Bài đã lưu trữ, cần khôi phục trước khi sửa."));
		}
		return item;
	}

	private void store(CmsPrincipal actor, ContentItem item, ContentDraft draft) {
		int next = saveVersion(actor, item, draft);
		audit.record(actor.id(), "CONTENT_SAVED", ENTITY, item.id(), Map.of("version", item.version()), Map.of("version", next));
	}

	/** @return the new version number */
	int saveVersion(CmsPrincipal actor, ContentItem item, ContentDraft draft) {
		prepare(item.id(), item.kind(), draft);
		int next = item.version() + 1;
		contents.updateVersion(item.id(), next);
		contents.insertRevision(item.id(), next, json.writeValueAsString(draft), actor.id());
		if (item.status() == Status.DRAFT) {
			write(item.id(), item.kind(), draft);
		}
		return next;
	}

	void prepare(UUID id, Kind kind, ContentDraft draft) {
		draft.normalize(kind);
		for (Text text : List.of(draft.vi, draft.en)) {
			if (text.slug == null && text.title != null) {
				String slug = Slugs.from(text.title);
				text.slug = slug.isEmpty() ? null : slug;
			}
		}
		List<String> problems = new ArrayList<>(DraftValidator.problems(kind, draft));
		checkSlug(id, kind, "vi", draft.vi).ifPresent(problems::add);
		checkSlug(id, kind, "en", draft.en).ifPresent(problems::add);
		if (!problems.isEmpty()) {
			throw new DraftRejectedException(problems);
		}
	}

	/** UC-03 A4. */
	private Optional<String> checkSlug(UUID id, Kind kind, String locale, Text text) {
		return text.slug == null ? Optional.empty()
				: contents.findBySlug(kind, locale, text.slug, id)
					.map(other -> "Đường dẫn \"" + text.slug + "\" đã được bài \"" + other.title() + "\" dùng.");
	}

	void write(UUID id, Kind kind, ContentDraft draft) {
		boolean written;
		try {
			written = writer.write(id, kind, draft, draft.service == null ? List.of()
					: draft.service.routes.stream().map(r -> DraftValidator.departures(r.departureTimes)).toList());
		}
		catch (DataIntegrityViolationException ex) {
			// Something picked in the form changed or vanished meanwhile, or a village of another region was chosen.
			throw new DraftRejectedException(List.of(String.valueOf(ex.getMessage()).contains("locality")
					? "Làng đã chọn không thuộc khu vực đã chọn."
					: "Một mục bạn chọn vừa bị xóa hoặc đường dẫn vừa được bài khác dùng. Kiểm tra lại rồi lưu."));
		}
		if (!written) {
			throw new DraftRejectedException(List.of("Khu vực này đã có bài giới thiệu khác."));
		}
	}

	ContentDraft read(Revision revision) {
		return json.readValue(revision.snapshot(), ContentDraft.class);
	}

}
