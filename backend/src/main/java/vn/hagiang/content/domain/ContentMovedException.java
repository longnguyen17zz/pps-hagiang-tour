package vn.hagiang.content.domain;

/** UC-19 A1, D-19: the item is public under another address. */
public class ContentMovedException extends RuntimeException {

	private final Lang lang;

	private final String slug;

	public ContentMovedException(Lang lang, String slug) {
		this.lang = lang;
		this.slug = slug;
	}

	public Lang lang() {
		return lang;
	}

	public String slug() {
		return slug;
	}

}
