package vn.hagiang.media.domain;

/** Whether the people in a photo agreed to it being shown. */
public enum ConsentStatus {

	NOT_NEEDED("Không cần"), OBTAINED("Đã có"), MISSING("Chưa có");

	private final String label;

	ConsentStatus(String label) {
		this.label = label;
	}

	public String label() {
		return label;
	}

}
