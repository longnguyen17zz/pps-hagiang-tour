package vn.hagiang.content.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import vn.hagiang.content.domain.Codes.SourceType;
import vn.hagiang.content.domain.Codes.Topic;
import vn.hagiang.content.domain.ContentDraft;

/** FR-CMS-02: what an item still lacks before it may be published. Photo rights are added with HG-06. */
final class PublishRules {

	private PublishRules() {
	}

	static List<String> missing(ContentDraft draft, Collection<SourceType> sources, LocalDate today) {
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
		return missing;
	}

}
