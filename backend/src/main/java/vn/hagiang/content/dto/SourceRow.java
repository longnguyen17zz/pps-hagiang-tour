package vn.hagiang.content.dto;

import java.util.UUID;

import vn.hagiang.content.domain.Codes.SourceType;

public record SourceRow(UUID id, SourceType type, String title, String url) {
}
