package vn.hagiang.content.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import vn.hagiang.content.domain.Codes.SourceType;
import vn.hagiang.content.dto.SourceForm;
import vn.hagiang.content.dto.SourceRow;

@Repository
public class SourceRepository {

	private final JdbcClient jdbc;

	SourceRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	public List<SourceRow> search(String q, int limit, int offset) {
		return jdbc.sql("""
				select id, type, title, url from source
				where cast(:q as text) is null
				   or strpos(unaccent(lower(concat_ws(' ', title, url))), unaccent(lower(:q))) > 0
				order by lower(title), id limit :limit offset :offset""")
			.param("q", q).param("limit", limit).param("offset", offset).query(SourceRow.class).list();
	}

	public Optional<SourceForm> find(UUID id) {
		return jdbc.sql("select type, title, url, collected_by, collected_at, rights_note from source where id = ?").param(id)
			.query(SourceForm.class).optional();
	}

	public List<SourceType> findTypes(Collection<UUID> ids) {
		return ids.isEmpty() ? List.of()
				: jdbc.sql("select type from source where id in (:ids)").param("ids", ids).query(SourceType.class).list();
	}

	public UUID insert(SourceForm s) {
		return jdbc.sql("""
				insert into source (type, title, url, collected_by, collected_at, rights_note)
				values (?, ?, ?, ?, ?, ?) returning id""")
			.params(s.type().name(), s.title(), s.url(), s.collectedBy(), s.collectedAt(), s.rightsNote()).query(UUID.class).single();
	}

	public void update(UUID id, SourceForm s) {
		jdbc.sql("""
				update source set type = ?, title = ?, url = ?, collected_by = ?, collected_at = ?, rights_note = ? where id = ?""")
			.params(s.type().name(), s.title(), s.url(), s.collectedBy(), s.collectedAt(), s.rightsNote(), id).update();
	}

	public void delete(UUID id) {
		jdbc.sql("delete from source where id = ?").param(id).update();
	}

}
