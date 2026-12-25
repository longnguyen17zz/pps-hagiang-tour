package vn.hagiang.content.dto;

import java.util.UUID;

/** One field that differs from the public version. Null means empty. The ids are set for photos that still exist. */
public record Change(String field, String before, String after, UUID photoBefore, UUID photoAfter) {
}
