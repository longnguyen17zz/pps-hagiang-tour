package vn.hagiang.content.dto;

import java.util.UUID;

/** An item that uses a source, a village or another item. */
public record Usage(UUID id, String title) {
}
