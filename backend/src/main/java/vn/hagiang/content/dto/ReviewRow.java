package vn.hagiang.content.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import vn.hagiang.content.domain.Codes.Kind;
import vn.hagiang.content.domain.Codes.Status;

/** submittedAt is Vietnam time. */
public record ReviewRow(UUID id, int version, Kind kind, Status status, String submitter, LocalDateTime submittedAt, String title) {
}
