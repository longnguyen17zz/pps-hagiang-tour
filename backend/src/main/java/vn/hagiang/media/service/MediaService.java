package vn.hagiang.media.service;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import vn.hagiang.cms.domain.CmsNotFoundException;
import vn.hagiang.cms.domain.CmsPrincipal;
import vn.hagiang.cms.domain.CmsRuleException;
import vn.hagiang.cms.service.AuditService;
import vn.hagiang.common.NotPublicException;
import vn.hagiang.common.PublicDataChanged;
import vn.hagiang.content.dto.Usage;
import vn.hagiang.content.service.ContentService;
import vn.hagiang.media.domain.DuplicatePhotoException;
import vn.hagiang.media.dto.MediaFilter;
import vn.hagiang.media.dto.MediaForm;
import vn.hagiang.media.dto.MediaRow;
import vn.hagiang.media.repository.MediaRepository;

/** FR-CMS-05, UC-24. The audit log leaves out author and consent number: they lead to a person. */
@Service
public class MediaService {

	public static final int PAGE_SIZE = 24;

	private static final String ENTITY = "media_asset";

	private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

	private static final int REMINDER_LIMIT = 100;

	private final MediaRepository media;

	private final MediaStorage storage;

	private final ImageProcessor images;

	private final ContentService contents;

	private final AuditService audit;

	private final ApplicationEventPublisher events;

	private final TransactionTemplate transaction;

	private final DataSize maxSize;

	private final int reminderDays;

	/** One photo at a time, so memory use does not grow with the number of uploads. */
	private final Semaphore processing = new Semaphore(1);

	private final Duration queueWait = Duration.ofSeconds(30);

	MediaService(MediaRepository media, MediaStorage storage, ImageProcessor images, ContentService contents, AuditService audit,
			ApplicationEventPublisher events, TransactionTemplate transaction, @Value("${media.max-size}") DataSize maxSize,
			@Value("${media.expiry-reminder-days}") int reminderDays) {
		this.media = media;
		this.storage = storage;
		this.images = images;
		this.contents = contents;
		this.audit = audit;
		this.events = events;
		this.transaction = transaction;
		this.maxSize = maxSize;
		this.reminderDays = reminderDays;
	}

	public static LocalDate today() {
		return LocalDate.now(VIETNAM);
	}

	public DataSize maxSize() {
		return maxSize;
	}

	public int reminderDays() {
		return reminderDays;
	}

	/** One row more than a page, so the caller can tell whether another page follows. */
	public List<MediaRow> search(MediaFilter filter, int page) {
		return media.search(filter, today().plusDays(reminderDays), PAGE_SIZE + 1, page * PAGE_SIZE);
	}

	/** FR-CMS-04, UC-27: licenses that have run out or soon will, and public photos that lost their consent. */
	public List<MediaRow> needingAttention() {
		return media.findNeedingAttention(today().plusDays(reminderDays), REMINDER_LIMIT);
	}

	public MediaRow get(UUID id) {
		return media.find(id).orElseThrow(CmsNotFoundException::new);
	}

	public List<Usage> usages(UUID id) {
		return contents.usages(id);
	}

	/** A copy without location or camera data. */
	public Resource file(UUID id, boolean thumb) {
		return storage.open(get(id).id(), thumb);
	}

	/** D-20: only while a published item shows it and its rights allow it, asked every time. */
	public Resource publicFile(UUID id, boolean thumb) {
		Resource file = storage.open(id, thumb);
		if (!media.isPublic(id) || !file.exists()) {
			throw new NotPublicException();
		}
		return file;
	}

	/** Reading the picture takes seconds, so only the insert runs in a transaction. */
	public UUID upload(CmsPrincipal actor, MultipartFile file, MediaForm form) throws IOException {
		if (file.isEmpty()) {
			throw new CmsRuleException("Chọn file ảnh.");
		}
		if (file.getSize() > maxSize.toBytes()) {
			throw new CmsRuleException("Ảnh quá nặng, tối đa " + maxSize.toMegabytes() + " MB.");
		}
		// While waiting the file stays on disk; it is read into memory only when its turn comes.
		boolean turn = false;
		try {
			turn = processing.tryAcquire(queueWait.toMillis(), TimeUnit.MILLISECONDS);
			if (!turn) {
				throw new CmsRuleException("Đang có nhiều ảnh được xử lý. Đợi một phút rồi tải lại.");
			}
			return store(actor, file.getBytes(), form);
		}
		catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(ex);
		}
		finally {
			if (turn) {
				processing.release();
			}
		}
	}

	private UUID store(CmsPrincipal actor, byte[] file, MediaForm form) {
		String checksum = sha256(file);
		media.findByChecksum(checksum).ifPresent(existing -> {
			throw new DuplicatePhotoException(existing);
		});
		ImageProcessor.Processed image = images.process(file);
		UUID id = timeOrderedId();
		String storageKey = id + "." + image.extension();
		storage.save(id, storageKey, file, image.web(), image.thumb());
		try {
			transaction.executeWithoutResult(status -> {
				media.insert(id, storageKey, image.mime(), image.width(), image.height(), checksum, form);
				audit.record(actor.id(), "MEDIA_UPLOADED", ENTITY, id, null, summary(form));
			});
			return id;
		}
		catch (RuntimeException ex) {
			storage.delete(id, storageKey);
			if (ex instanceof DuplicateKeyException) {
				throw new DuplicatePhotoException(media.findByChecksum(checksum).orElseThrow(() -> ex));
			}
			throw ex;
		}
	}

	/** Takes effect at once, also for photos that are public: rights are facts about the photo, not content. */
	public void update(CmsPrincipal actor, UUID id, int version, MediaForm form) {
		transaction.executeWithoutResult(status -> {
			MediaRow before = media.lock(id).orElseThrow(CmsNotFoundException::new);
			if (before.version() != version) {
				throw new CmsRuleException("Có người vừa sửa thông tin ảnh này. Nội dung bạn nhập vẫn còn ở đây nhưng chưa được lưu. "
						+ "Mở lại ảnh ở tab khác để xem bản mới rồi sửa trên đó.");
			}
			media.update(id, form);
			Map<String, Object> after = summary(form);
			after.put("also_changed", unnamedChanges(before, form));
			audit.record(actor.id(), "MEDIA_CHANGED", ENTITY, id, summary(before), after);
			events.publishEvent(new PublicDataChanged());
		});
	}

	/** UC-24 A5. */
	public void delete(CmsPrincipal actor, UUID id) {
		MediaRow deleted = transaction.execute(status -> {
			MediaRow before = media.lock(id).orElseThrow(CmsNotFoundException::new);
			List<Usage> usages = contents.usages(id);
			if (!usages.isEmpty()) {
				throw new CmsRuleException(ContentService.inUse(usages));
			}
			try {
				media.delete(id);
			}
			catch (DataIntegrityViolationException ex) {
				throw new CmsRuleException("Ảnh vừa được gắn vào một bài, không xóa được.");
			}
			audit.record(actor.id(), "MEDIA_DELETED", ENTITY, id, summary(before), null);
			return before;
		});
		storage.delete(id, deleted.storageKey());
	}

	/** Which of the personal fields changed, without their values. */
	private static List<String> unnamedChanges(MediaRow before, MediaForm after) {
		List<String> names = new ArrayList<>();
		if (!Objects.equals(before.author(), after.author())) {
			names.add("author");
		}
		if (!Objects.equals(before.sourceUrl(), after.sourceUrl())) {
			names.add("source_url");
		}
		if (!Objects.equals(before.consentRef(), after.showsPeople() ? after.consentRef() : null)) {
			names.add("consent_ref");
		}
		return names;
	}

	private static Map<String, Object> summary(MediaForm f) {
		return summary(f.license(), f.licenseExpiresAt(), f.showsPeople(), f.consentStatus());
	}

	private static Map<String, Object> summary(MediaRow m) {
		return summary(m.license(), m.licenseExpiresAt(), m.showsPeople(), m.consentStatus());
	}

	/** LinkedHashMap because the date may be null. */
	private static Map<String, Object> summary(String license, LocalDate expires, boolean people, Object consent) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("license", license);
		map.put("license_expires_at", expires);
		map.put("shows_people", people);
		map.put("consent_status", consent);
		return map;
	}

	/** UUID version 7: sorts by creation time, which the photo list uses. */
	private static UUID timeOrderedId() {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		return new UUID(System.currentTimeMillis() << 16 | 0x7000 | random.nextInt(0x1000),
				random.nextLong() >>> 2 | 0x8000000000000000L);
	}

	private static String sha256(byte[] bytes) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException(ex);
		}
	}

}
