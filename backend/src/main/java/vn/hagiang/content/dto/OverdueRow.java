package vn.hagiang.content.dto;

import java.time.LocalDate;
import java.util.UUID;

public record OverdueRow(UUID id, String title, LocalDate checkedAt, LocalDate checkDueAt) {
}
