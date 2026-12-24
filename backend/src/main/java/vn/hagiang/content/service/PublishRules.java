package vn.hagiang.content.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import vn.hagiang.content.domain.Codes.SourceType;
import vn.hagiang.content.domain.Codes.Topic;
import vn.hagiang.content.domain.ContentDraft;
import vn.hagiang.content.domain.ContentDraft.Photo;
import vn.hagiang.media.domain.ConsentStatus;
import vn.hagiang.media.dto.MediaRow;

/** FR-CMS-02: what an item still lacks before it may be published. */
final class PublishRules {

	private PublishRules() {
	}

	static List<String> missing(ContentDraft draft, Collection<SourceType> sources, Map<UUID, MediaRow> media,
			LocalDate today) {
		List<String> missing = new ArrayList<>();
		if (!draft.vi.ready && !draft.en.ready) {
			missing.add("Chưa ngôn ngữ nào được đánh dấu sẵn sàng hiển thị.");
		}
		if (draft.checkedAt == null) {
			missing.add("Thiếu ngày kiểm tra thông tin.");
		}
		else if (draft.checkedAt.isAfter(today)) {
			missing.add("Ngày kiểm tra đang ở tương lai.");
		}
		if (sources.isEmpty()) {
			missing.add("Thiếu nguồn.");
		}
		else if (draft.guide != null && (draft.guide.topic == Topic.PERMIT || draft.guide.topic == Topic.LICENSE)
				&& !sources.contains(SourceType.OFFICIAL)) {
			missing.add("Bài về giấy phép hoặc bằng lái cần ít nhất một nguồn chính thức.");
		}
		for (int i = 0; i < draft.photos.size(); i++) {
			photo(missing, "Ảnh " + (i + 1), draft, draft.photos.get(i), media, today);
		}
		return missing;
	}

	/** UC-04 A2, A8. */
	private static void photo(List<String> missing, String name, ContentDraft draft, Photo photo, Map<UUID, MediaRow> media,
			LocalDate today) {
		MediaRow asset = media.get(photo.mediaId);
		if (asset == null) {
			missing.add(name + " đã bị xóa khỏi thư viện.");
			return;
		}
		String who = name + " (tác giả " + asset.author() + ")";
		if (asset.expired(today)) {
			missing.add(who + " đã hết quyền sử dụng.");
		}
		if (asset.consentStatus() == ConsentStatus.MISSING) {
			missing.add(who + " có người nhưng chưa có đồng ý.");
		}
		if (draft.vi.ready && photo.altVi == null) {
			missing.add(who + " thiếu mô tả tiếng Việt.");
		}
		if (draft.en.ready && photo.altEn == null) {
			missing.add(who + " thiếu mô tả tiếng Anh.");
		}
	}

}
