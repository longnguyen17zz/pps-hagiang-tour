package vn.hagiang.content.domain;

/** A generous box around Hà Giang. Catches swapped or mistyped coordinates, not exact borders. */
public final class GeoArea {

	public static final String MESSAGE = "Tọa độ phải nằm trong vùng Hà Giang (vĩ độ 22,1 đến 23,5; kinh độ 104,2 đến 105,7). Kiểm tra xem có đảo hai số không.";

	private GeoArea() {
	}

	public static boolean contains(double lat, double lng) {
		return lat >= 22.1 && lat <= 23.5 && lng >= 104.2 && lng <= 105.7;
	}

	/** True when both are empty, or both are given and inside the area. */
	public static boolean isValidPair(Double lat, Double lng) {
		return lat == null ? lng == null : lng != null && contains(lat, lng);
	}

}
