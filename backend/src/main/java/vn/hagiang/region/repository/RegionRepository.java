package vn.hagiang.region.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import vn.hagiang.region.dto.LocalityForm;
import vn.hagiang.region.dto.LocalityRow;
import vn.hagiang.region.dto.RegionRow;

@Repository
public class RegionRepository {

	private static final String REGION = """
			select r.id, r.name_vi, r.name_en, ST_Y(r.location::geometry) as lat, ST_X(r.location::geometry) as lng, r.content_id,
			       coalesce(vi.title, en.title) as article
			from region r
			left join translation vi on vi.content_id = r.content_id and vi.locale = 'vi'
			left join translation en on en.content_id = r.content_id and en.locale = 'en'
			""";

	private static final String LOCALITY = """
			select l.id, l.region_id, r.name_vi as region_name, l.name_vi, l.name_en, ST_Y(l.location::geometry) as lat,
			       ST_X(l.location::geometry) as lng, l.loop_km
			from locality l join region r on r.id = l.region_id
			""";

	private static final String POINT = "ST_SetSRID(ST_MakePoint(cast(? as float8), cast(? as float8)), 4326)::geography";

	private final JdbcClient jdbc;

	RegionRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	public List<RegionRow> findRegions() {
		return jdbc.sql(REGION + "order by r.sort_order").query(RegionRow.class).list();
	}

	public Optional<RegionRow> findRegion(UUID id) {
		return jdbc.sql(REGION + "where r.id = ?").param(id).query(RegionRow.class).optional();
	}

	public void updateLocation(UUID id, Double lat, Double lng) {
		jdbc.sql("update region set location = " + POINT + " where id = ?").params(lng, lat, id).update();
	}

	public List<LocalityRow> findLocalities() {
		return jdbc.sql(LOCALITY + "order by r.sort_order, l.loop_km nulls last, l.name_vi").query(LocalityRow.class).list();
	}

	public Optional<LocalityRow> findLocality(UUID id) {
		return jdbc.sql(LOCALITY + "where l.id = ?").param(id).query(LocalityRow.class).optional();
	}

	/** Empty when the code is taken. */
	public Optional<UUID> insertLocality(UUID regionId, String code, LocalityForm f) {
		return jdbc.sql("insert into locality (region_id, code, name_vi, name_en, location, loop_km) values (?, ?, ?, ?, " + POINT
				+ ", ?) on conflict (code) do nothing returning id")
			.params(regionId, code, f.nameVi(), f.nameEn(), f.lng(), f.lat(), f.loopKm()).query(UUID.class).optional();
	}

	public void updateLocality(UUID id, LocalityForm f) {
		jdbc.sql("update locality set name_vi = ?, name_en = ?, location = " + POINT + ", loop_km = ? where id = ?")
			.params(f.nameVi(), f.nameEn(), f.lng(), f.lat(), f.loopKm(), id).update();
	}

	public void deleteLocality(UUID id) {
		jdbc.sql("delete from locality where id = ?").param(id).update();
	}

}
