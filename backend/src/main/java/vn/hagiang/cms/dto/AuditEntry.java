package vn.hagiang.cms.dto;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.UUID;

public record AuditEntry(OffsetDateTime createdAt, String actor, String action, String entity, UUID entityId, String before,
		String after) {

	public ZonedDateTime localTime() {
		return createdAt.atZoneSameInstant(ZoneId.of("Asia/Ho_Chi_Minh"));
	}

}
