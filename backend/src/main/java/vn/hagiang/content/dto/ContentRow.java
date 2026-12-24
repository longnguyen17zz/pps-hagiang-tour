package vn.hagiang.content.dto;

import java.time.LocalDate;
import java.util.UUID;

import vn.hagiang.content.domain.Codes.Kind;
import vn.hagiang.content.domain.Codes.Status;

public record ContentRow(UUID id, Kind kind, Status status, String title, String region, LocalDate checkedAt, String author,
		boolean hasVi, boolean hasEn, boolean pending) {
}
