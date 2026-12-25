package vn.hagiang.content.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import vn.hagiang.content.dto.Change;
import vn.hagiang.content.repository.ContentRepository;

/** UC-04 step 2: which fields differ between two saved versions, in words a reviewer reads. */
@Component
class DraftComparer {

	private static final Pattern UUID_TEXT = Pattern.compile("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}");

	private static final Map<String, String> LABELS = Map.ofEntries(Map.entry("vi", "Tiếng Việt"), Map.entry("en", "Tiếng Anh"),
			Map.entry("title", "Tiêu đề"), Map.entry("slug", "Đường dẫn"), Map.entry("summary", "Tóm tắt"),
			Map.entry("body", "Nội dung"), Map.entry("seoTitle", "Tiêu đề trên Google"),
			Map.entry("seoDescription", "Mô tả trên Google"), Map.entry("ready", "Sẵn sàng hiển thị"),
			Map.entry("checkedAt", "Ngày kiểm tra"), Map.entry("checkDueAt", "Nhắc kiểm tra lại"),
			Map.entry("sections", "Mục thông tin"), Map.entry("key", "Loại"), Map.entry("headingVi", "Tiêu đề (Việt)"),
			Map.entry("headingEn", "Tiêu đề (Anh)"), Map.entry("bodyVi", "Nội dung (Việt)"), Map.entry("bodyEn", "Nội dung (Anh)"),
			Map.entry("photos", "Ảnh"), Map.entry("mediaId", "File ảnh"), Map.entry("altVi", "Mô tả (Việt)"),
			Map.entry("altEn", "Mô tả (Anh)"), Map.entry("captionVi", "Chú thích (Việt)"), Map.entry("captionEn", "Chú thích (Anh)"),
			Map.entry("illustrative", "Ảnh minh họa"), Map.entry("faqs", "Hỏi đáp"), Map.entry("questionVi", "Câu hỏi (Việt)"), Map.entry("questionEn", "Câu hỏi (Anh)"),
			Map.entry("answerVi", "Trả lời (Việt)"), Map.entry("answerEn", "Trả lời (Anh)"), Map.entry("sourceIds", "Nguồn"),
			Map.entry("regionId", "Khu vực"), Map.entry("localityId", "Làng"), Map.entry("lat", "Vĩ độ"), Map.entry("lng", "Kinh độ"),
			Map.entry("place", "Địa điểm"), Map.entry("service", "Dịch vụ"), Map.entry("itinerary", "Lịch trình"),
			Map.entry("guide", "Cẩm nang"), Map.entry("category", "Loại"), Map.entry("subtype", "Loại phụ"),
			Map.entry("addressCurrent", "Địa chỉ hiện hành"), Map.entry("visitMinutesMin", "Tham quan ít nhất (phút)"),
			Map.entry("visitMinutesMax", "Tham quan nhiều nhất (phút)"), Map.entry("name", "Tên"), Map.entry("address", "Địa chỉ"),
			Map.entry("phone", "Điện thoại"), Map.entry("website", "Website"), Map.entry("rentsMotorbike", "Có cho thuê xe máy"),
			Map.entry("priceMin", "Giá thấp nhất"), Map.entry("priceMax", "Giá cao nhất"), Map.entry("priceUnit", "Đơn vị tính giá"),
			Map.entry("operatingStatus", "Tình trạng hoạt động"), Map.entry("routes", "Tuyến xe"),
			Map.entry("originVi", "Nơi đi (Việt)"), Map.entry("originEn", "Nơi đi (Anh)"),
			Map.entry("destinationVi", "Nơi đến (Việt)"), Map.entry("destinationEn", "Nơi đến (Anh)"),
			Map.entry("vehicleType", "Loại xe"), Map.entry("durationMin", "Thời gian đi ít nhất"),
			Map.entry("durationMax", "Thời gian đi nhiều nhất"), Map.entry("departureTimes", "Giờ chạy tham khảo"),
			Map.entry("pickupNoteVi", "Điểm đón (Việt)"), Map.entry("pickupNoteEn", "Điểm đón (Anh)"),
			Map.entry("difficulty", "Độ khó"), Map.entry("distanceKm", "Số km"), Map.entry("path", "Tuyến đường trên bản đồ"),
			Map.entry("days", "Ngày"), Map.entry("titleVi", "Tiêu đề (Việt)"), Map.entry("titleEn", "Tiêu đề (Anh)"),
			Map.entry("summaryVi", "Tóm tắt (Việt)"), Map.entry("summaryEn", "Tóm tắt (Anh)"),
			Map.entry("travelMinutes", "Phút đi đường"), Map.entry("meals", "Bữa ăn"), Map.entry("overnightRegionId", "Nghỉ đêm ở"),
			Map.entry("stops", "Điểm dừng"), Map.entry("placeId", "Địa điểm"), Map.entry("suggestedTime", "Giờ gợi ý"),
			Map.entry("noteVi", "Ghi chú (Việt)"), Map.entry("noteEn", "Ghi chú (Anh)"),
			Map.entry("legDistanceKm", "Km từ điểm trước"), Map.entry("legMinutes", "Phút từ điểm trước"),
			Map.entry("topic", "Chủ đề"), Map.entry("months", "Tháng"), Map.entry("tempMin", "Nhiệt độ thấp nhất"),
			Map.entry("tempMax", "Nhiệt độ cao nhất"), Map.entry("weatherVi", "Thời tiết (Việt)"),
			Map.entry("weatherEn", "Thời tiết (Anh)"), Map.entry("highlightVi", "Nổi bật (Việt)"),
			Map.entry("highlightEn", "Nổi bật (Anh)"), Map.entry("crowdLevel", "Mức độ đông"));

	private final JsonMapper json;

	private final ContentRepository contents;

	DraftComparer(JsonMapper json, ContentRepository contents) {
		this.json = json;
		this.contents = contents;
	}

	List<Change> compare(String before, String after) {
		Map<String, String> old = new LinkedHashMap<>();
		Map<String, String> now = new LinkedHashMap<>();
		flatten("", json.readTree(before), old);
		flatten("", json.readTree(after), now);
		Set<String> fields = new LinkedHashSet<>(now.keySet());
		fields.addAll(old.keySet());
		fields.removeIf(field -> Objects.equals(old.get(field), now.get(field)));

		Set<UUID> ids = new LinkedHashSet<>();
		for (String field : fields) {
			addId(ids, old.get(field));
			addId(ids, now.get(field));
		}
		Map<UUID, String> names = contents.findNames(ids);
		List<Change> changes = new ArrayList<>();
		fields.forEach(field -> changes.add(new Change(field, readable(old.get(field), names), readable(now.get(field), names),
				photo(field, old.get(field), names), photo(field, now.get(field), names))));
		return changes;
	}

	private static void flatten(String label, JsonNode node, Map<String, String> into) {
		if (node.isObject()) {
			node.properties().forEach(e -> {
				String name = LABELS.getOrDefault(e.getKey(), e.getKey());
				flatten(label.isEmpty() ? name : label + " › " + name, e.getValue(), into);
			});
		}
		else if (node.isArray()) {
			for (int i = 0; i < node.size(); i++) {
				flatten(label + " " + (i + 1), node.get(i), into);
			}
		}
		else if (node.isBoolean()) {
			into.put(label, node.booleanValue() ? "Có" : "Không");
		}
		else if (!node.isNull()) {
			into.put(label, node.asString());
		}
	}

	/** Two photos by one author read the same, so the reviewer gets to see them. */
	private static UUID photo(String field, String value, Map<UUID, String> names) {
		if (value == null || !field.endsWith(LABELS.get("mediaId"))) {
			return null;
		}
		UUID id = UUID.fromString(value);
		return names.containsKey(id) ? id : null;
	}

	private static void addId(Set<UUID> ids, String value) {
		if (value != null && UUID_TEXT.matcher(value).matches()) {
			ids.add(UUID.fromString(value));
		}
	}

	private static String readable(String value, Map<UUID, String> names) {
		if (value != null && UUID_TEXT.matcher(value).matches()) {
			return names.getOrDefault(UUID.fromString(value), "(đã xóa)");
		}
		return value;
	}

}
