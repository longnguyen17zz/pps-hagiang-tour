package vn.hagiang.cms.controller;

import java.beans.PropertyEditorSupport;
import java.text.Normalizer;

import org.springframework.web.bind.WebDataBinder;

/** Trims form text, turns blanks into null, and stores Vietnamese accents in one form (NFC) so search and slugs match. */
public final class CleanText extends PropertyEditorSupport {

	private CleanText() {
	}

	public static void register(WebDataBinder binder) {
		binder.registerCustomEditor(String.class, new CleanText());
	}

	@Override
	public void setAsText(String text) {
		String clean = text == null ? "" : Normalizer.normalize(text.replace("\u0000", ""), Normalizer.Form.NFC).strip();
		setValue(clean.isEmpty() ? null : clean);
	}

	@Override
	public String getAsText() {
		return getValue() == null ? "" : getValue().toString();
	}

}
