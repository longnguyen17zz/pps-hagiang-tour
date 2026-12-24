package vn.hagiang.content.dto;

import java.time.LocalDateTime;

/** savedAt is Vietnam time. */
public record VersionRow(int version, LocalDateTime savedAt, String author, String title) {
}
