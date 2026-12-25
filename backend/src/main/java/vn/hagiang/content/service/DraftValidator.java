package vn.hagiang.content.service;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import vn.hagiang.content.domain.Codes.Kind;
import vn.hagiang.content.domain.ContentDraft;
import vn.hagiang.content.domain.ContentDraft.Day;
import vn.hagiang.content.domain.ContentDraft.Faq;
import vn.hagiang.content.domain.ContentDraft.Month;
import vn.hagiang.content.domain.ContentDraft.Photo;
import vn.hagiang.content.domain.ContentDraft.Route;
import vn.hagiang.content.domain.ContentDraft.Section;
import vn.hagiang.content.domain.ContentDraft.Stop;
import vn.hagiang.content.domain.ContentDraft.Text;
import vn.hagiang.content.domain.GeoArea;
import vn.hagiang.content.domain.Slugs;

/** What a draft needs before it can be saved. Requirements for publishing are in PublishRules. */
final class DraftValidator {

	private static final Pattern URL = Pattern.compile("(?i)https?://\\S+");

	private static final int SHORT = 300;

	private static final int LONG = 5_000;

	private static final int BODY = 100_000;

	private final List<String> problems = new ArrayList<>();

	private DraftValidator() {
	}

	static List<String> problems(Kind kind, ContentDraft draft) {
		DraftValidator v = new DraftValidator();
		v.common(draft);
		switch (kind) {
			case REGION -> v.require(draft.regionId != null, "Chọn khu vực mà bài này giới thiệu.");
			case PLACE -> v.place(draft);
			case SERVICE -> v.service(draft);
			case ITINERARY -> v.itinerary(draft);
			case GUIDE -> v.guide(draft);
		}
		return v.problems;
	}

	private void common(ContentDraft d) {
		require(d.vi.title != null || d.en.title != null, "Nhập tiêu đề ít nhất một ngôn ngữ.");
		text("tiếng Việt", d.vi);
		text("tiếng Anh", d.en);
		for (Section s : d.sections) {
			require(s.key != null, "Chọn loại cho mọi mục thông tin.");
			require(s.bodyVi != null || s.bodyEn != null, "Mục thông tin cần có nội dung.");
			require(s.headingVi == null || s.bodyVi != null, "Mục thông tin có tiêu đề tiếng Việt thì cần nội dung tiếng Việt.");
			require(s.headingEn == null || s.bodyEn != null, "Mục thông tin có tiêu đề tiếng Anh thì cần nội dung tiếng Anh.");
			max(SHORT, "Tiêu đề mục thông tin", s.headingVi, s.headingEn);
			max(LONG, "Mục thông tin", s.bodyVi, s.bodyEn);
		}
		require(d.checkedAt == null || d.checkDueAt == null || d.checkDueAt.isAfter(d.checkedAt),
				"Ngày nhắc kiểm tra lại phải sau ngày kiểm tra.");
		require(d.photos.stream().noneMatch(p -> p.mediaId == null), "Chọn ảnh cho mọi dòng ảnh.");
		require(d.photos.stream().map(p -> p.mediaId).distinct().count() == d.photos.size(), "Mỗi ảnh chỉ gắn một lần trong bài.");
		for (Photo p : d.photos) {
			max(SHORT, "Mô tả hoặc chú thích ảnh", p.altVi, p.altEn, p.captionVi, p.captionEn);
		}
		for (Faq f : d.faqs) {
			require((f.questionVi == null) == (f.answerVi == null) && (f.questionEn == null) == (f.answerEn == null),
					"Mỗi câu hỏi cần câu trả lời cùng ngôn ngữ.");
			max(SHORT, "Câu hỏi", f.questionVi, f.questionEn);
			max(LONG, "Câu trả lời", f.answerVi, f.answerEn);
		}
	}

	private void text(String language, Text t) {
		require(t.title != null || Stream.of(t.slug, t.summary, t.body, t.seoTitle, t.seoDescription).allMatch(s -> s == null) && !t.ready,
				"Phần " + language + " có nội dung nhưng thiếu tiêu đề.");
		require(t.slug == null || Slugs.isValid(t.slug),
				"Đường dẫn " + language + " chỉ gồm chữ thường không dấu, số và dấu gạch ngang, tối đa " + Slugs.MAX_LENGTH + " ký tự.");
		require(t.title == null || t.slug != null, "Không tạo được đường dẫn " + language + " từ tiêu đề, hãy tự nhập.");
		max(SHORT, "Tiêu đề " + language, t.title, t.seoTitle);
		max(LONG, "Tóm tắt " + language, t.summary, t.seoDescription);
		max(BODY, "Nội dung " + language, t.body);
	}

	private void located(ContentDraft d) {
		require(d.regionId != null, "Chọn khu vực.");
		require(GeoArea.isValidPair(d.lat, d.lng), GeoArea.MESSAGE);
	}

	private void place(ContentDraft d) {
		located(d);
		require(d.place.category != null, "Chọn loại địa điểm.");
		range("Thời gian tham quan", 1, d.place.visitMinutesMin, d.place.visitMinutesMax);
		max(SHORT, "Địa chỉ", d.place.addressCurrent);
	}

	private void service(ContentDraft d) {
		located(d);
		ContentDraft.Service s = d.service;
		require(s.category != null, "Chọn loại dịch vụ.");
		require(s.category == null || s.category.allows(s.subtype), "Loại phụ không thuộc loại dịch vụ đã chọn.");
		require(s.name != null, "Nhập tên dịch vụ.");
		require(s.website == null || URL.matcher(s.website).matches(), "Website phải bắt đầu bằng http:// hoặc https://.");
		range("Giá tham khảo", 0, s.priceMin, s.priceMax);
		require(s.priceMin == null && s.priceMax == null || s.priceUnit != null, "Có giá thì chọn đơn vị tính giá.");
		max(SHORT, "Tên, địa chỉ hoặc số điện thoại", s.name, s.address, s.phone);
		max(2_000, "Website", s.website);
		for (Route r : s.routes) {
			require(Stream.of(r.originVi, r.originEn, r.destinationVi, r.destinationEn).noneMatch(x -> x == null),
					"Mỗi tuyến xe cần nơi đi và nơi đến bằng cả hai ngôn ngữ.");
			range("Thời gian chạy xe", 1, r.durationMin, r.durationMax);
			range("Giá vé tham khảo", 0, r.priceMin, r.priceMax);
			require(departures(r.departureTimes) != null, "Giờ chạy viết dạng 07:00, 13:30.");
			max(SHORT, "Tuyến xe", r.originVi, r.originEn, r.destinationVi, r.destinationEn, r.vehicleType);
			max(LONG, "Ghi chú điểm đón", r.pickupNoteVi, r.pickupNoteEn);
		}
	}

	private void itinerary(ContentDraft d) {
		require(!d.itinerary.days.isEmpty(), "Lịch trình cần ít nhất một ngày.");
		require(d.itinerary.days.size() <= 15, "Lịch trình tối đa 15 ngày.");
		distance(d.itinerary.distanceKm);
		max(SHORT, "Độ khó", d.itinerary.difficulty);
		for (Day day : d.itinerary.days) {
			distance(day.distanceKm);
			range("Thời gian đi trong ngày", 0, day.travelMinutes, null);
			max(SHORT, "Tiêu đề ngày", day.titleVi, day.titleEn);
			max(LONG, "Tóm tắt ngày", day.summaryVi, day.summaryEn);
			require(day.stops.size() <= 30, "Mỗi ngày tối đa 30 điểm dừng.");
			for (Stop stop : day.stops) {
				require(stop.placeId != null || stop.noteVi != null || stop.noteEn != null, "Điểm dừng cần địa điểm hoặc ghi chú.");
				distance(stop.legDistanceKm);
				range("Thời gian giữa hai điểm", 0, stop.legMinutes, null);
				max(LONG, "Ghi chú điểm dừng", stop.noteVi, stop.noteEn);
			}
		}
	}

	private void guide(ContentDraft d) {
		require(d.guide.topic != null, "Chọn chủ đề cẩm nang.");
		for (Month m : d.guide.months) {
			require(m.tempMin == null || m.tempMax == null || m.tempMax >= m.tempMin,
					"Nhiệt độ cao nhất phải lớn hơn hoặc bằng nhiệt độ thấp nhất.");
			max(LONG, "Bảng theo tháng", m.weatherVi, m.weatherEn, m.highlightVi, m.highlightEn);
		}
	}

	/** Null when the text is not a list of times. */
	static List<LocalTime> departures(String text) {
		if (text == null) {
			return List.of();
		}
		try {
			return Stream.of(text.split("[,;\\s]+")).filter(s -> !s.isEmpty()).map(LocalTime::parse).distinct().sorted().toList();
		}
		catch (DateTimeParseException ex) {
			return null;
		}
	}

	/** FR-ITIN-02, UC-23 A3: worth telling the editor, but does not stop saving. */
	static List<String> warnings(ContentDraft d) {
		if (d.itinerary == null || d.itinerary.distanceKm == null || d.itinerary.days.stream().anyMatch(day -> day.distanceKm == null)) {
			return List.of();
		}
		BigDecimal sum = d.itinerary.days.stream().map(day -> day.distanceKm).reduce(BigDecimal.ZERO, BigDecimal::add);
		return sum.compareTo(d.itinerary.distanceKm) == 0 ? List.of()
				: List.of("Tổng km các ngày là " + sum + ", khác tổng của lịch trình là " + d.itinerary.distanceKm + ".");
	}

	private void distance(BigDecimal km) {
		require(km == null || km.scale() == 1 && km.signum() >= 0 && km.compareTo(new BigDecimal("99999.9")) <= 0, "Số km không hợp lệ.");
	}

	private void range(String name, int least, Integer min, Integer max) {
		require((min == null || min >= least) && (max == null || max >= least) && (min == null || max == null || max >= min),
				name + " không hợp lệ: kiểm tra số nhỏ nhất và lớn nhất.");
	}

	private void max(int length, String name, String... values) {
		for (String value : values) {
			require(value == null || value.length() <= length, name + " quá dài, tối đa " + length + " ký tự.");
		}
	}

	/** Each message once, however many rows break the rule. */
	private void require(boolean ok, String problem) {
		if (!ok && !problems.contains(problem)) {
			problems.add(problem);
		}
	}

}
