package vn.hagiang.content.dto;

/** One field that differs from the public version. Null means empty. */
public record Change(String field, String before, String after) {
}
