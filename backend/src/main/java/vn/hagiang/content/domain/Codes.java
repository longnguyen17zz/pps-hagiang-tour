package vn.hagiang.content.domain;

import java.util.Set;

/** Fixed value lists of docs/ba/data-dictionary-erd.md, with the labels the CMS shows. */
public final class Codes {

	private Codes() {
	}

	public interface Labeled {

		String name();

		String label();

	}

	public enum Kind implements Labeled {

		REGION("Bài giới thiệu khu vực"), PLACE("Địa điểm"), ITINERARY("Lịch trình"), SERVICE("Dịch vụ"), GUIDE("Cẩm nang");

		private final String label;

		Kind(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}

	}

	public enum Status implements Labeled {

		DRAFT("Bản nháp"), IN_REVIEW("Chờ duyệt"), PUBLISHED("Đã publish"), ARCHIVED("Lưu trữ");

		private final String label;

		Status(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}

	}

	public enum SectionKey implements Labeled {

		HIGHLIGHT("Nổi bật"), TIP("Mẹo"), OPENING("Giờ mở cửa"), FEE("Phí"), PRICE("Ghi chú giá"),
		REQUIREMENT("Điều kiện, giấy tờ"), GETTING_THERE("Đường đến"), GETTING_AROUND("Đi lại tại chỗ"), FUEL("Xăng xe"),
		WEATHER("Thời tiết"), FOOD("Ăn gì"), STAY_ADVICE("Ở đâu"), NOTICE("Lưu ý");

		private final String label;

		SectionKey(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}

	}

	public enum PlaceCategory implements Labeled {

		VIEWPOINT("Điểm ngắm cảnh"), VILLAGE("Làng"), MARKET("Chợ"), PASS("Đèo"), CAVE("Hang"), HERITAGE("Di sản"), OTHER("Khác");

		private final String label;

		PlaceCategory(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}

	}

	public enum Subtype implements Labeled {

		HOMESTAY("Homestay"), HOTEL("Khách sạn"), HOSTEL("Hostel"), RESORT("Resort"), RESTAURANT("Quán ăn"), CAFE("Cà phê"),
		SEMI_AUTO("Xe số"), MANUAL("Xe côn tay"), EASY_RIDER("Có người chở");

		private final String label;

		Subtype(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}

	}

	public enum ServiceCategory implements Labeled {

		STAY("Chỗ ở", Set.of(Subtype.HOMESTAY, Subtype.HOTEL, Subtype.HOSTEL, Subtype.RESORT)),
		VEHICLE_RENTAL("Thuê xe", Set.of(Subtype.SEMI_AUTO, Subtype.MANUAL, Subtype.EASY_RIDER)),
		FOOD("Ăn uống", Set.of(Subtype.RESTAURANT, Subtype.CAFE)), TRANSPORT("Xe khách", Set.of()),
		TOUR_OPERATOR("Công ty tour", Set.of()), OTHER("Khác", Set.of());

		private final String label;

		private final Set<Subtype> subtypes;

		ServiceCategory(String label, Set<Subtype> subtypes) {
			this.label = label;
			this.subtypes = subtypes;
		}

		@Override
		public String label() {
			return label;
		}

		public boolean allows(Subtype subtype) {
			return subtype == null || subtypes.contains(subtype);
		}

	}

	public enum PriceUnit implements Labeled {

		PER_NIGHT("mỗi đêm"), PER_DAY("mỗi ngày"), PER_PERSON("mỗi người");

		private final String label;

		PriceUnit(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}

	}

	/** Whether the business was open on the check date. Never says whether it has room (D-01). */
	public enum OperatingStatus implements Labeled {

		UNKNOWN("Chưa xác nhận"), REPORTED_OPEN("Được báo đang hoạt động"), REPORTED_CLOSED("Được báo đã đóng cửa");

		private final String label;

		OperatingStatus(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}

	}

	public enum Meal implements Labeled {

		BREAKFAST("Sáng"), LUNCH("Trưa"), DINNER("Tối");

		private final String label;

		Meal(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}

	}

	public enum Topic implements Labeled {

		SEASON("Mùa"), PERMIT("Giấy phép"), LICENSE("Bằng lái"), SAFETY("An toàn"), TRANSPORT("Đi lại"), HOLIDAY("Lễ Tết"),
		CULTURE("Văn hóa"), OTHER("Khác");

		private final String label;

		Topic(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}

	}

	public enum CrowdLevel implements Labeled {

		LOW("Vắng"), MEDIUM("Vừa"), HIGH("Đông");

		private final String label;

		CrowdLevel(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}

	}

	public enum SourceType implements Labeled {

		FIELD("Khảo sát thực địa"), OFFICIAL("Nguồn chính thức"), INTERVIEW("Phỏng vấn"), WEB("Trang web");

		private final String label;

		SourceType(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}

	}

}
