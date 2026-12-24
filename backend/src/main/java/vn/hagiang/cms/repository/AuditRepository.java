package vn.hagiang.cms.repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import vn.hagiang.cms.dto.AuditEntry;
import vn.hagiang.cms.dto.AuditFilter;

@Repository
public class AuditRepository {

	private final JdbcClient jdbc;

	AuditRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	public void insert(UUID actorId, String action, String entity, UUID entityId, String beforeJson, String afterJson) {
		jdbc.sql("""
				insert into audit_log (actor_id, action, entity, entity_id, before, after)
				values (?, ?, ?, ?, cast(? as jsonb), cast(? as jsonb))""")
			.params(actorId, action, entity, entityId, beforeJson, afterJson).update();
	}

	/** Newest first. Dates are calendar days in Vietnam, both ends included. */
	public List<AuditEntry> find(AuditFilter filter, int limit, int offset) {
		return jdbc.sql("""
				select l.created_at, u.email as actor, l.action, l.entity, l.entity_id,
				       jsonb_pretty(l.before) as before, jsonb_pretty(l.after) as after
				from audit_log l left join cms_user u on u.id = l.actor_id
				where (cast(:actor as text) is null or strpos(lower(u.email), lower(:actor)) > 0)
				  and (cast(:action as text) is null or l.action = :action)
				  and (cast(:from as date) is null
				       or l.created_at >= cast(:from as date)::timestamp at time zone 'Asia/Ho_Chi_Minh')
				  and (cast(:to as date) is null
				       or l.created_at < (cast(:to as date) + 1)::timestamp at time zone 'Asia/Ho_Chi_Minh')
				order by l.created_at desc, l.id limit :limit offset :offset""")
			.param("actor", blankToNull(filter.actor()))
			.param("action", blankToNull(filter.action()))
			.param("from", toText(filter.from()))
			.param("to", toText(filter.to()))
			.param("limit", limit)
			.param("offset", offset)
			.query((rs, row) -> new AuditEntry(rs.getObject("created_at", OffsetDateTime.class), rs.getString("actor"),
					rs.getString("action"), rs.getString("entity"), rs.getObject("entity_id", UUID.class),
					rs.getString("before"), rs.getString("after")))
			.list();
	}

	public List<String> findActions() {
		return jdbc.sql("select distinct action from audit_log order by action").query(String.class).list();
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}

	private static String toText(LocalDate date) {
		return date == null ? null : date.toString();
	}

}
