package vn.hagiang.content.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import vn.hagiang.content.domain.Codes.Kind;
import vn.hagiang.content.domain.Codes.Status;
import vn.hagiang.content.dto.ContentFilter;
import vn.hagiang.content.dto.ContentItem;
import vn.hagiang.content.dto.ContentRow;
import vn.hagiang.content.dto.Option;
import vn.hagiang.content.dto.Usage;

/** Items, their saved versions and review requests. DraftWriter fills the per-kind tables. */
@Repository
public class ContentRepository {

	private static final String ITEM = """
			select c.*, exists (select 1 from approval_flow f where f.content_id = c.id and f.status = 'PENDING') as pending
			from content_item c where c.id = ?""";

	private final JdbcClient jdbc;

	ContentRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	public Optional<ContentItem> find(UUID id) {
		return jdbc.sql(ITEM).param(id).query(ContentRepository::item).optional();
	}

	/** Every change starts here, so two changes to one item happen one after the other. */
	public Optional<ContentItem> lock(UUID id) {
		// Two statements: the second one sees what the previous lock holder committed.
		jdbc.sql("select id from content_item where id = ? for update").param(id).query(UUID.class).optional();
		return find(id);
	}

	public UUID insert(Kind kind, UUID author) {
		return jdbc.sql("insert into content_item (kind, created_by) values (?, ?) returning id").params(kind.name(), author)
			.query(UUID.class).single();
	}

	public void updateVersion(UUID id, int version) {
		jdbc.sql("update content_item set version = ? where id = ?").params(version, id).update();
	}

	public void updateStatus(UUID id, Status status) {
		jdbc.sql("update content_item set status = ? where id = ?").params(status.name(), id).update();
	}

	public void insertRevision(UUID id, int version, String snapshot, UUID author) {
		jdbc.sql("insert into content_revision (content_id, version, snapshot, created_by) values (?, ?, cast(? as jsonb), ?)")
			.params(id, version, snapshot, author).update();
	}

	public Revision latestRevision(UUID id) {
		return jdbc.sql("""
				select r.snapshot::text as snapshot, r.created_at, u.email from content_revision r
				join cms_user u on u.id = r.created_by
				where r.content_id = ? order by r.version desc limit 1""").param(id)
			.query((rs, row) -> new Revision(rs.getString("snapshot"), rs.getObject("created_at", OffsetDateTime.class),
					rs.getString("email"))).single();
	}

	public void insertReview(UUID id, UUID submitter) {
		jdbc.sql("insert into approval_flow (content_id, submitted_by) values (?, ?)").params(id, submitter).update();
	}

	public void cancelReview(UUID id) {
		jdbc.sql("update approval_flow set status = 'CANCELLED', decided_at = now() where content_id = ? and status = 'PENDING'")
			.param(id).update();
	}

	public void delete(UUID id) {
		jdbc.sql("delete from approval_flow where content_id = ?").param(id).update();
		jdbc.sql("delete from content_revision where content_id = ?").param(id).update();
		jdbc.sql("update region set content_id = null where content_id = ?").param(id).update();
		jdbc.sql("delete from content_item where id = ?").param(id).update();
	}

	/** The item that already uses this address, looking at saved but unpublished edits too. */
	public Optional<Usage> findBySlug(Kind kind, String locale, String slug, UUID except) {
		return jdbc.sql("""
				select c.id, coalesce(vi.title, en.title) as title from content_item c
				left join translation vi on vi.content_id = c.id and vi.locale = 'vi'
				left join translation en on en.content_id = c.id and en.locale = 'en'
				where c.kind = :kind and (cast(:except as uuid) is null or c.id <> cast(:except as uuid))
				  and (exists (select 1 from translation t where t.content_id = c.id and t.locale = :locale and t.slug = :slug)
				       or (select r.snapshot -> :locale ->> 'slug' from content_revision r
				           where r.content_id = c.id order by r.version desc limit 1) = :slug)
				limit 1""")
			.param("kind", kind.name()).param("locale", locale).param("slug", slug)
			.param("except", except == null ? null : except.toString()).query(Usage.class).optional();
	}

	/** Items that point at this id (a source, a village or a place), in live tables or in the latest saved edit. */
	public List<Usage> findUsages(UUID target) {
		return jdbc.sql("""
				select c.id, coalesce(vi.title, en.title) as title from content_item c
				left join translation vi on vi.content_id = c.id and vi.locale = 'vi'
				left join translation en on en.content_id = c.id and en.locale = 'en'
				where c.id <> :id and (
				    exists (select 1 from content_source x where x.content_id = c.id and x.source_id = :id)
				    or exists (select 1 from place x where x.content_id = c.id and x.locality_id = :id)
				    or exists (select 1 from service_listing x where x.content_id = c.id and x.locality_id = :id)
				    or exists (select 1 from itinerary_day d join itinerary_stop s on s.day_id = d.id
				               where d.itinerary_id = c.id and s.place_id = :id)
				    or (select strpos(r.snapshot::text, cast(:id as text)) from content_revision r
				        where r.content_id = c.id order by r.version desc limit 1) > 0)
				order by title limit 20""").param("id", target).query(Usage.class).list();
	}

	public List<Option> findPlaceOptions() {
		return jdbc.sql("""
				select p.content_id as id, r.name_vi || ': ' || coalesce(vi.title, en.title) as label
				from place p join content_item c on c.id = p.content_id join region r on r.id = p.region_id
				left join translation vi on vi.content_id = c.id and vi.locale = 'vi'
				left join translation en on en.content_id = c.id and en.locale = 'en'
				where c.status <> 'ARCHIVED' order by r.sort_order, label""")
			.query((rs, row) -> new Option(rs.getString("id"), rs.getString("label"))).list();
	}

	/** UC-23 A2. */
	public List<String> findUnpublishedTitles(List<UUID> places) {
		if (places.isEmpty()) {
			return List.of();
		}
		return jdbc.sql("""
				select coalesce(vi.title, en.title) from content_item c
				left join translation vi on vi.content_id = c.id and vi.locale = 'vi'
				left join translation en on en.content_id = c.id and en.locale = 'en'
				where c.id in (:ids) and c.status <> 'PUBLISHED' order by 1""").param("ids", places).query(String.class).list();
	}

	/** FR-CMS-10, UC-22. */
	public List<ContentRow> search(ContentFilter f, UUID me, int limit, int offset) {
		return jdbc.sql("""
				select c.id, c.kind, c.status, coalesce(vi.title, en.title) as title, r.name_vi as region, c.checked_at,
				       u.email as author, vi.content_id is not null as has_vi, en.content_id is not null as has_en,
				       exists (select 1 from approval_flow f where f.content_id = c.id and f.status = 'PENDING') as pending
				from content_item c join cms_user u on u.id = c.created_by
				left join translation vi on vi.content_id = c.id and vi.locale = 'vi'
				left join translation en on en.content_id = c.id and en.locale = 'en'
				left join place p on p.content_id = c.id
				left join service_listing s on s.content_id = c.id
				left join region own on own.content_id = c.id
				left join region r on r.id = coalesce(p.region_id, s.region_id, own.id)
				where (cast(:q as text) is null
				       or strpos(unaccent(lower(concat_ws(' ', vi.title, en.title))), unaccent(lower(:q))) > 0)
				  and (cast(:kind as text) is null or c.kind = :kind)
				  and (cast(:status as text) is null or c.status = :status)
				  and (cast(:region as uuid) is null or r.id = cast(:region as uuid))
				  and (not :mine or c.created_by = :me)
				  and (not :untranslated or vi.content_id is null or en.content_id is null)
				order by (select max(created_at) from content_revision v where v.content_id = c.id) desc, c.id
				limit :limit offset :offset""")
			.param("q", f.q()).param("kind", f.kind() == null ? null : f.kind().name())
			.param("status", f.status() == null ? null : f.status().name())
			.param("region", f.region() == null ? null : f.region().toString())
			.param("mine", f.mine()).param("me", me).param("untranslated", f.untranslated())
			.param("limit", limit).param("offset", offset).query(ContentRow.class).list();
	}

	private static ContentItem item(ResultSet rs, int row) throws SQLException {
		return new ContentItem(rs.getObject("id", UUID.class), Kind.valueOf(rs.getString("kind")),
				Status.valueOf(rs.getString("status")), rs.getInt("version"), rs.getObject("created_by", UUID.class),
				rs.getObject("published_at", OffsetDateTime.class), rs.getBoolean("pending"));
	}

	public record Revision(String snapshot, OffsetDateTime createdAt, String author) {
	}

}
