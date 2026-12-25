package vn.hagiang.content.repository;

import java.time.LocalTime;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import vn.hagiang.content.domain.Codes.Kind;
import vn.hagiang.content.domain.Codes.SectionKey;
import vn.hagiang.content.domain.ContentDraft;
import vn.hagiang.content.domain.ContentDraft.Day;
import vn.hagiang.content.domain.ContentDraft.Faq;
import vn.hagiang.content.domain.ContentDraft.Month;
import vn.hagiang.content.domain.ContentDraft.Photo;
import vn.hagiang.content.domain.ContentDraft.Route;
import vn.hagiang.content.domain.ContentDraft.Section;
import vn.hagiang.content.domain.ContentDraft.Stop;
import vn.hagiang.content.domain.ContentDraft.Text;

/**
 * Copies a draft into the tables the public site reads. Runs on every save of an
 * unpublished item, and once at publishing for an item that is already public.
 * Child rows are replaced; rows that other tables point at are updated in place.
 */
@Repository
public class DraftWriter {

	private static final String POINT = "ST_SetSRID(ST_MakePoint(cast(? as float8), cast(? as float8)), 4326)::geography";

	private final JdbcClient jdbc;

	DraftWriter(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	/** @return false when the region already has another introduction */
	public boolean write(UUID id, Kind kind, ContentDraft d, List<List<LocalTime>> departures) {
		update("update content_item set checked_at = ?, check_due_at = ? where id = ?", d.checkedAt, d.checkDueAt, id);
		for (String table : List.of("translation", "content_section", "faq_item", "content_source", "media_usage")) {
			update("delete from " + table + " where content_id = ?", id);
		}
		translation(id, kind, "vi", d.vi);
		translation(id, kind, "en", d.en);
		sections(id, d.sections);
		faqs(id, d.faqs);
		d.sourceIds.forEach(source -> update("insert into content_source (content_id, source_id) values (?, ?)", id, source));
		photos(id, d.photos);
		switch (kind) {
			case REGION -> {
				update("update region set content_id = null where content_id = ? and id <> ?", id, d.regionId);
				return update("update region set content_id = ? where id = ? and (content_id is null or content_id = ?)", id,
						d.regionId, id) == 1;
			}
			case PLACE -> place(id, d);
			case SERVICE -> service(id, d, departures);
			case ITINERARY -> itinerary(id, d.itinerary);
			case GUIDE -> guide(id, d.guide);
		}
		return true;
	}

	private void translation(UUID id, Kind kind, String locale, Text t) {
		if (t.title != null) {
			update("""
					insert into translation (content_id, kind, locale, slug, title, summary, body, seo_title, seo_description, is_ready)
					values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""", id, kind.name(), locale, t.slug, t.title, t.summary, t.body, t.seoTitle,
					t.seoDescription, t.ready);
		}
	}

	private void sections(UUID id, List<Section> sections) {
		Map<SectionKey, Integer> next = new EnumMap<>(SectionKey.class);
		for (Section s : sections) {
			int position = next.merge(s.key, 1, Integer::sum);
			section(id, "vi", s.key, position, s.headingVi, s.bodyVi);
			section(id, "en", s.key, position, s.headingEn, s.bodyEn);
		}
	}

	private void section(UUID id, String locale, SectionKey key, int position, String heading, String body) {
		if (body != null) {
			update("insert into content_section (content_id, locale, section_key, position, heading, body) values (?, ?, ?, ?, ?, ?)",
					id, locale, key.name(), position, heading, body);
		}
	}

	private void faqs(UUID id, List<Faq> faqs) {
		int position = 0;
		for (Faq f : faqs) {
			position++;
			faq(id, "vi", position, f.questionVi, f.answerVi);
			faq(id, "en", position, f.questionEn, f.answerEn);
		}
	}

	private void faq(UUID id, String locale, int position, String question, String answer) {
		if (question != null) {
			update("insert into faq_item (content_id, locale, position, question, answer) values (?, ?, ?, ?, ?)", id, locale,
					position, question, answer);
		}
	}

	private void photos(UUID id, List<Photo> photos) {
		int position = 0;
		for (Photo p : photos) {
			update("""
					insert into media_usage (content_id, media_id, position, alt_vi, alt_en, caption_vi, caption_en, is_illustrative)
					values (?, ?, ?, ?, ?, ?, ?, ?)""", id, p.mediaId, ++position, p.altVi, p.altEn, p.captionVi, p.captionEn,
					p.illustrative);
		}
	}

	private void place(UUID id, ContentDraft d) {
		update("""
				insert into place (content_id, category, region_id, locality_id, location, address_current,
				                   visit_minutes_min, visit_minutes_max)
				values (?, ?, ?, ?, %s, ?, ?, ?)
				on conflict (content_id) do update set category = excluded.category, region_id = excluded.region_id,
				    locality_id = excluded.locality_id, location = excluded.location,
				    address_current = excluded.address_current, visit_minutes_min = excluded.visit_minutes_min,
				    visit_minutes_max = excluded.visit_minutes_max""".formatted(POINT), id, d.place.category.name(), d.regionId,
				d.localityId, d.lng, d.lat, d.place.addressCurrent, d.place.visitMinutesMin, d.place.visitMinutesMax);
	}

	private void service(UUID id, ContentDraft d, List<List<LocalTime>> departures) {
		ContentDraft.Service s = d.service;
		update("""
				insert into service_listing (content_id, category, subtype, region_id, locality_id, location, name, address, phone,
				                             website, rents_motorbike, price_min, price_max, price_unit, operating_status)
				values (?, ?, ?, ?, ?, %s, ?, ?, ?, ?, ?, ?, ?, ?, ?)
				on conflict (content_id) do update set category = excluded.category, subtype = excluded.subtype,
				    region_id = excluded.region_id, locality_id = excluded.locality_id, location = excluded.location,
				    name = excluded.name, address = excluded.address, phone = excluded.phone, website = excluded.website,
				    rents_motorbike = excluded.rents_motorbike, price_min = excluded.price_min, price_max = excluded.price_max,
				    price_unit = excluded.price_unit, operating_status = excluded.operating_status""".formatted(POINT), id,
				s.category.name(), name(s.subtype), d.regionId, d.localityId, d.lng, d.lat, s.name, s.address, s.phone, s.website,
				s.rentsMotorbike, s.priceMin, s.priceMax, name(s.priceUnit), s.operatingStatus.name());
		update("delete from transport_route where service_id = ?", id);
		for (int i = 0; i < s.routes.size(); i++) {
			Route r = s.routes.get(i);
			String times = departures.get(i).stream().map(LocalTime::toString).collect(Collectors.joining(",", "{", "}"));
			update("""
					insert into transport_route (service_id, origin_vi, origin_en, destination_vi, destination_en, vehicle_type,
					    duration_min, duration_max, price_min, price_max, departure_times, pickup_note_vi, pickup_note_en)
					values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, cast(? as time[]), ?, ?)""", id, r.originVi, r.originEn, r.destinationVi,
					r.destinationEn, r.vehicleType, r.durationMin, r.durationMax, r.priceMin, r.priceMax, times, r.pickupNoteVi,
					r.pickupNoteEn);
		}
	}

	private void itinerary(UUID id, ContentDraft.Itinerary t) {
		update("""
				insert into itinerary (content_id, days, difficulty, distance_km, path)
				values (?, ?, ?, ?, ST_GeomFromGeoJSON(cast(? as text))::geography)
				on conflict (content_id) do update set days = excluded.days, difficulty = excluded.difficulty,
				    distance_km = excluded.distance_km, path = excluded.path""", id, t.days.size(), t.difficulty, t.distanceKm, t.path);
		update("delete from itinerary_day where itinerary_id = ?", id);
		for (int i = 0; i < t.days.size(); i++) {
			Day day = t.days.get(i);
			String meals = day.meals.stream().map(Enum::name).collect(Collectors.joining(",", "{", "}"));
			UUID dayId = jdbc.sql("""
					insert into itinerary_day (itinerary_id, day_no, title_vi, title_en, summary_vi, summary_en, distance_km,
					    travel_minutes, meals, overnight_region_id)
					values (?, ?, ?, ?, ?, ?, ?, ?, cast(? as text[]), ?) returning id""")
				.params(Arrays.asList(id, i + 1, day.titleVi, day.titleEn, day.summaryVi, day.summaryEn, day.distanceKm,
						day.travelMinutes, meals, day.overnightRegionId))
				.query(UUID.class).single();
			for (int j = 0; j < day.stops.size(); j++) {
				Stop stop = day.stops.get(j);
				update("""
						insert into itinerary_stop (day_id, position, place_id, suggested_time, note_vi, note_en, leg_distance_km,
						    leg_minutes) values (?, ?, ?, ?, ?, ?, ?, ?)""", dayId, j + 1, stop.placeId, stop.suggestedTime, stop.noteVi,
						stop.noteEn, stop.legDistanceKm, stop.legMinutes);
			}
		}
	}

	private void guide(UUID id, ContentDraft.Guide g) {
		update("insert into guide (content_id, topic) values (?, ?) on conflict (content_id) do update set topic = excluded.topic", id,
				g.topic.name());
		update("delete from month_note where content_id = ?", id);
		for (int i = 0; i < g.months.size(); i++) {
			Month m = g.months.get(i);
			if (!m.blank()) {
				update("""
						insert into month_note (content_id, month, temp_min, temp_max, weather_vi, weather_en, highlight_vi,
						    highlight_en, crowd_level) values (?, ?, ?, ?, ?, ?, ?, ?, ?)""", id, i + 1, m.tempMin, m.tempMax,
						m.weatherVi, m.weatherEn, m.highlightVi, m.highlightEn, name(m.crowdLevel));
			}
		}
	}

	private int update(String sql, Object... params) {
		return jdbc.sql(sql).params(params).update();
	}

	private static String name(Enum<?> value) {
		return value == null ? null : value.name();
	}

}
