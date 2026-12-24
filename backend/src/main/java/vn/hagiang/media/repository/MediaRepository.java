package vn.hagiang.media.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import vn.hagiang.media.dto.MediaFilter;
import vn.hagiang.media.dto.MediaForm;
import vn.hagiang.media.dto.MediaRow;

@Repository
public class MediaRepository {

	private static final String ROW = """
			select m.*, exists (select 1 from media_usage u where u.media_id = m.id) as used from media_asset m
			""";

	private final JdbcClient jdbc;

	MediaRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	public Optional<MediaRow> find(UUID id) {
		return jdbc.sql(ROW + "where m.id = ?").param(id).query(MediaRow.class).optional();
	}

	public List<MediaRow> findAll(Collection<UUID> ids) {
		return ids.isEmpty() ? List.of() : jdbc.sql(ROW + "where m.id in (:ids)").param("ids", ids).query(MediaRow.class).list();
	}

	public Optional<UUID> findByChecksum(String checksum) {
		return jdbc.sql("select id from media_asset where checksum = ?").param(checksum).query(UUID.class).optional();
	}

	/** Newest first: ids start with the upload time. Alt texts are searched too, as photos have no title. */
	public List<MediaRow> search(MediaFilter f, LocalDate expiresBy, int limit, int offset) {
		return jdbc.sql(ROW + """
				where (cast(:q as text) is null
				       or strpos(unaccent(lower(concat_ws(' ', m.author, m.license, m.source_url,
				              (select string_agg(concat_ws(' ', u.alt_vi, u.alt_en), ' ') from media_usage u where u.media_id = m.id)))),
				          unaccent(lower(:q))) > 0)
				  and (cast(:need as text) is distinct from 'EXPIRING' or m.license_expires_at <= :expiresBy)
				  and (cast(:need as text) is distinct from 'CONSENT' or m.consent_status = 'MISSING')
				order by m.id desc limit :limit offset :offset""")
			.param("q", f.q()).param("need", f.need() == null ? null : f.need().name()).param("expiresBy", expiresBy)
			.param("limit", limit).param("offset", offset).query(MediaRow.class).list();
	}

	/** FR-CMS-04: soonest first, photos in use before the rest. */
	public List<MediaRow> findExpiring(LocalDate by, int limit) {
		return jdbc.sql(ROW + "where m.license_expires_at <= ? order by used desc, m.license_expires_at, m.id limit ?")
			.params(by, limit).query(MediaRow.class).list();
	}

	public void insert(UUID id, String storageKey, String mime, int width, int height, String checksum, MediaForm f) {
		jdbc.sql("""
				insert into media_asset (id, storage_key, mime, width, height, checksum, author, license, source_url,
				    license_expires_at, shows_people, consent_status, consent_ref)
				values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""")
			.params(id, storageKey, mime, width, height, checksum, f.author(), f.license(), f.sourceUrl(), f.licenseExpiresAt(),
					f.showsPeople(), f.consentStatus().name(), f.showsPeople() ? f.consentRef() : null)
			.update();
	}

	public void update(UUID id, MediaForm f) {
		jdbc.sql("""
				update media_asset set author = ?, license = ?, source_url = ?, license_expires_at = ?, shows_people = ?,
				    consent_status = ?, consent_ref = ? where id = ?""")
			.params(f.author(), f.license(), f.sourceUrl(), f.licenseExpiresAt(), f.showsPeople(), f.consentStatus().name(),
					f.showsPeople() ? f.consentRef() : null, id)
			.update();
	}

	public void delete(UUID id) {
		jdbc.sql("delete from media_asset where id = ?").param(id).update();
	}

}
