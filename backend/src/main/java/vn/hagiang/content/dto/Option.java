package vn.hagiang.content.dto;

import java.util.Arrays;
import java.util.List;

import vn.hagiang.content.domain.Codes.Labeled;

/** One entry of a select box. */
public record Option(String id, String label) {

	public static List<Option> of(Labeled[] values) {
		return Arrays.stream(values).map(v -> new Option(v.name(), v.label())).toList();
	}

}
