package vn.hagiang.content.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;

import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import tools.jackson.databind.json.JsonMapper;

import vn.hagiang.content.domain.Codes.CrowdLevel;
import vn.hagiang.content.domain.Codes.Kind;
import vn.hagiang.content.domain.Codes.Meal;
import vn.hagiang.content.domain.Codes.OperatingStatus;
import vn.hagiang.content.domain.Codes.PlaceCategory;
import vn.hagiang.content.domain.Codes.PriceUnit;
import vn.hagiang.content.domain.Codes.SectionKey;
import vn.hagiang.content.domain.Codes.ServiceCategory;
import vn.hagiang.content.domain.Codes.SourceType;
import vn.hagiang.content.domain.Codes.Subtype;
import vn.hagiang.content.domain.Codes.Topic;
import vn.hagiang.content.domain.Lang;
import vn.hagiang.content.dto.PublicViews.Article;
import vn.hagiang.content.dto.PublicViews.Card;
import vn.hagiang.content.dto.PublicViews.Day;
import vn.hagiang.content.dto.PublicViews.Faq;
import vn.hagiang.content.dto.PublicViews.GuideCard;
import vn.hagiang.content.dto.PublicViews.ItineraryCard;
import vn.hagiang.content.dto.PublicViews.Line;
import vn.hagiang.content.dto.PublicViews.Locality;
import vn.hagiang.content.dto.PublicViews.Month;
import vn.hagiang.content.dto.PublicViews.Photo;
import vn.hagiang.content.dto.PublicViews.PlaceCard;
import vn.hagiang.content.dto.PublicViews.Position;
import vn.hagiang.content.dto.PublicViews.Region;
import vn.hagiang.content.dto.PublicViews.RegionCard;
import vn.hagiang.content.dto.PublicViews.SearchGroup;
import vn.hagiang.content.dto.PublicViews.SearchHit;
import vn.hagiang.content.dto.PublicViews.Section;
import vn.hagiang.content.dto.PublicViews.ServiceCard;
import vn.hagiang.content.dto.PublicViews.SitemapEntry;
import vn.hagiang.content.dto.PublicViews.Source;
import vn.hagiang.content.dto.PublicViews.Stop;
import vn.hagiang.content.dto.PublicViews.StopPlace;
import vn.hagiang.content.dto.PublicViews.TransportRoute;

/**
 * Reads for the public API. Content comes only from the public_ views (V7), which hold nothing but
 * published items; other tables are joined to a row of public_item.
 */
@Repository
public class PublicContentRepository {

	private static final String CARD = " i.id, i.slug, i.title, i.summary, i.checked_at, ";

	private static final String PHOTO = """
			\sph.id as photo_id, ph.width as photo_width, ph.height as photo_height, ph.alt as photo_alt,
			 ph.caption as photo_caption, ph.is_illustrative as photo_illustrative, ph.author as photo_author,
			 ph.license as photo_license, ph.source_url as photo_source_url""";

	/** The first photo that may be shown. */
	private static final String COVER = """
			\sleft join lateral (select * from public_photo x where x.content_id = i.id and x.locale = i.locale
			                    order by x.position limit 1) ph on true""";

	private static final String REGION = " g.code as region_code, g.slug as region_slug, g.name as region_name, ";

	private static final String LOCALITY = " v.code as locality_code, v.name as locality_name, ";

	private static final String LOCATED = """
			\sjoin public_region g on g.id = p.region_id and g.locale = i.locale
			 left join public_locality v on v.id = p.locality_id and v.locale = i.locale""";

	private final JdbcClient jdbc;

	private final JsonMapper json;

	PublicContentRepository(JdbcClient jdbc, JsonMapper json) {
		this.jdbc = jdbc;
		this.json = json;
	}

	public Optional<UUID> findId(Kind kind, Lang lang, String slug) {
		return jdbc.sql("select id from public_item where kind = ? and locale = ? and slug = ?")
			.params(kind.name(), lang.name(), slug).query(UUID.class).optional();
	}

	/** D-19. */
	public Optional<String> findNewSlug(Kind kind, Lang lang, String oldSlug) {
		return jdbc.sql("""
				select i.slug from slug_redirect r join public_item i on i.id = r.content_id and i.locale = r.locale
				where r.kind = ? and r.locale = ? and r.old_slug = ?""")
			.params(kind.name(), lang.name(), oldSlug).query(String.class).optional();
	}

	/** @param html turns the stored Markdown into safe HTML */
	public Article article(UUID id, Lang lang, UnaryOperator<String> html) {
		Map<String, String> slugs = new LinkedHashMap<>();
		jdbc.sql("select locale, slug from public_item where id = ? order by locale").param(id)
			.query((RowCallbackHandler) rs -> slugs.put(rs.getString(1), rs.getString(2)));
		List<Photo> photos = jdbc
			.sql("select " + PHOTO + " from public_photo ph where ph.content_id = ? and ph.locale = ? order by ph.position")
			.params(id, lang.name()).query((rs, row) -> photo(rs)).list();
		List<Section> sections = jdbc.sql("""
				select section_key, heading, body from content_section where content_id = ? and locale = ? order by position""")
			.params(id, lang.name())
			.query((rs, row) -> new Section(SectionKey.valueOf(rs.getString(1)), rs.getString(2), html.apply(rs.getString(3)))).list()
			.stream().sorted(Comparator.comparing(Section::key)).toList();
		List<Faq> faqs = jdbc.sql("select question, answer from faq_item where content_id = ? and locale = ? order by position")
			.params(id, lang.name()).query((rs, row) -> new Faq(rs.getString(1), html.apply(rs.getString(2)))).list();
		Kind kind = jdbc.sql("select kind from public_item where id = ? and locale = ?").params(id, lang.name())
			.query((rs, row) -> Kind.valueOf(rs.getString(1))).single();
		List<Source> sources = sources(kind).getOrDefault(id, List.of());
		return jdbc.sql("select * from public_item where id = ? and locale = ?").params(id, lang.name())
			.query((rs, row) -> new Article(id, rs.getString("slug"), rs.getString("title"), rs.getString("summary"),
					html.apply(rs.getString("body")), rs.getString("seo_title"), rs.getString("seo_description"),
					rs.getObject("checked_at", LocalDate.class), rs.getObject("published_at", OffsetDateTime.class), slugs, photos,
					sections, faqs, sources))
			.single();
	}

	/** By item. Titles and links of field trips and interviews stay here (UC-17 A1). */
	private Map<UUID, List<Source>> sources(Kind kind) {
		Map<UUID, List<Source>> sources = new HashMap<>();
		jdbc.sql("""
				select x.content_id, s.type, case when s.type in ('OFFICIAL', 'WEB') then s.title end as title,
				       case when s.type in ('OFFICIAL', 'WEB') then s.url end as url, s.collected_at
				from content_source x join source s on s.id = x.source_id
				where exists (select 1 from public_item i where i.id = x.content_id and i.kind = ?)
				order by s.type = 'OFFICIAL' desc, s.type, s.title, s.id""").param(kind.name())
			.query((RowCallbackHandler) rs -> sources.computeIfAbsent(rs.getObject("content_id", UUID.class), id -> new ArrayList<>())
				.add(new Source(SourceType.valueOf(rs.getString("type")), rs.getString("title"), rs.getString("url"),
						rs.getObject("collected_at", LocalDate.class))));
		return sources;
	}

	/** All seven, in route order. */
	public List<RegionCard> regions(Lang lang) {
		return jdbc.sql("select " + CARD + REGION + position("g") + PHOTO + """
				\sfrom public_region g left join public_item i on i.id = g.content_id and i.locale = g.locale""" + COVER + """
				\swhere g.locale = ? order by g.sort_order""").param(lang.name())
			.query((rs, row) -> new RegionCard(region(rs), position(rs), rs.getObject("id") == null ? null : card(rs))).list();
	}

	public List<PlaceCard> places(Lang lang) {
		return jdbc.sql("select " + CARD + REGION + LOCALITY + position("p") + """
				\sp.category, p.visit_minutes_min, p.visit_minutes_max,""" + PHOTO
				+ " from public_item i join place p on p.content_id = i.id" + LOCATED + COVER + """
				\swhere i.locale = ? order by g.sort_order, unaccent(lower(i.title)), i.id""").param(lang.name())
			.query((rs, row) -> new PlaceCard(card(rs), PlaceCategory.valueOf(rs.getString("category")), region(rs), locality(rs),
					position(rs), number(rs, "visit_minutes_min"), number(rs, "visit_minutes_max")))
			.list();
	}

	public String placeAddress(UUID place) {
		return jdbc.sql("select p.address_current as address from place p where p.content_id = ?").param(place)
			.query((rs, row) -> Optional.ofNullable(rs.getString("address"))).single().orElse(null);
	}

	/** Metres from this place to the closest public items of a kind, closest first. Empty when it has no position itself. */
	public Map<UUID, Integer> nearby(UUID place, Kind kind, Lang lang, int limit, int maxMetres) {
		String table = kind == Kind.PLACE ? "place" : "service_listing";
		String open = kind == Kind.PLACE ? "" : " and p.operating_status <> 'REPORTED_CLOSED'";
		Map<UUID, Integer> metres = new LinkedHashMap<>();
		jdbc.sql("select i.id, round(ST_Distance(p.location, me.location)) as metres from place me join " + table + """
				\sp on p.location is not null and p.content_id <> me.content_id
				 join public_item i on i.id = p.content_id and i.locale = ?
				 where me.content_id = ? and ST_DWithin(p.location, me.location, ?)""" + open + " order by 2, 1 limit ?")
			.params(lang.name(), place, maxMetres, limit)
			.query((RowCallbackHandler) rs -> metres.put(rs.getObject("id", UUID.class), rs.getInt("metres")));
		return metres;
	}

	public List<ItineraryCard> itineraries(Lang lang) {
		Map<UUID, Set<Region>> regions = new LinkedHashMap<>();
		jdbc.sql("""
				select x.itinerary_id, g.code as region_code, g.slug as region_slug, g.name as region_name from (
				    select d.itinerary_id, d.day_no, s.position, p.region_id from itinerary_day d
				    join itinerary_stop s on s.day_id = d.id join place p on p.content_id = s.place_id
				    join public_item i on i.id = p.content_id and i.locale = :lang
				    union all
				    select itinerary_id, day_no, 2147483647, overnight_region_id from itinerary_day) x
				join public_region g on g.id = x.region_id and g.locale = :lang
				order by x.itinerary_id, x.day_no, x.position""").param("lang", lang.name())
			.query((RowCallbackHandler) rs -> regions
				.computeIfAbsent(rs.getObject("itinerary_id", UUID.class), id -> new LinkedHashSet<>()).add(region(rs)));
		return jdbc.sql("select " + CARD + "t.days, t.difficulty, t.distance_km," + PHOTO
				+ " from public_item i join itinerary t on t.content_id = i.id" + COVER
				+ " where i.locale = ? order by t.days, unaccent(lower(i.title)), i.id").param(lang.name())
			.query((rs, row) -> {
				Card card = card(rs);
				return new ItineraryCard(card, rs.getInt("days"), rs.getString("difficulty"), rs.getBigDecimal("distance_km"),
						List.copyOf(regions.getOrDefault(card.id(), Set.of())));
			}).list();
	}

	/** Null when no route was recorded. */
	public Line path(UUID itinerary) {
		return jdbc.sql("select ST_AsGeoJSON(path) as path from itinerary where content_id = ?").param(itinerary)
			.query((rs, row) -> Optional.ofNullable(rs.getString("path"))).single()
			.map(path -> json.readValue(path, Line.class)).orElse(null);
	}

	/** The name of a place taken down comes from its last public version, never from a draft. */
	public List<Day> schedule(UUID itinerary, Lang lang) {
		Map<UUID, List<Stop>> stops = new LinkedHashMap<>();
		jdbc.sql("select s.day_id, s.position, s.place_id, s.suggested_time, s.leg_distance_km, s.leg_minutes, " + text("s.note", lang) + """
				\sas note, i.id, i.slug, i.title, coalesce(i.title, was.title) as place_name, p.category,""" + REGION + position("p").replaceAll(", $", "") + """
				\sfrom itinerary_day d join itinerary_stop s on s.day_id = d.id
				 left join public_item i on i.id = s.place_id and i.locale = :lang
				 left join place p on p.content_id = i.id
				 left join public_region g on g.id = p.region_id and g.locale = i.locale
				 left join lateral (
				     select case when (r.snapshot -> :lang ->> 'ready')::boolean then r.snapshot -> :lang ->> 'title' end as title
				     from content_revision r join content_item c on c.id = r.content_id and r.created_at <= c.published_at
				     where i.id is null and r.content_id = s.place_id order by r.version desc limit 1) was on true
				 where d.itinerary_id = :id order by d.day_no, s.position""").param("lang", lang.name()).param("id", itinerary)
			.query((RowCallbackHandler) rs -> {
				StopPlace place = rs.getObject("id") == null ? null : new StopPlace(rs.getObject("id", UUID.class),
						rs.getString("slug"), rs.getString("title"), PlaceCategory.valueOf(rs.getString("category")), region(rs),
						position(rs));
				stops.computeIfAbsent(rs.getObject("day_id", UUID.class), day -> new ArrayList<>())
					.add(new Stop(rs.getInt("position"), place,
							place == null && rs.getObject("place_id") != null, rs.getString("place_name"),
							rs.getObject("suggested_time", LocalTime.class), rs.getString("note"),
							rs.getBigDecimal("leg_distance_km"), number(rs, "leg_minutes")));
			});
		return jdbc.sql("select d.id, d.day_no, d.distance_km, d.travel_minutes, d.meals, " + text("d.title", lang) + " as title, "
				+ text("d.summary", lang) + " as summary," + REGION.replaceAll(", $", "") + """
				\sfrom itinerary_day d left join public_region g on g.id = d.overnight_region_id and g.locale = ?
				 where d.itinerary_id = ? order by d.day_no""").params(lang.name(), itinerary)
			.query((rs, row) -> new Day(rs.getInt("day_no"), rs.getString("title"), rs.getString("summary"),
					rs.getBigDecimal("distance_km"), number(rs, "travel_minutes"),
					texts(rs, "meals").stream().map(Meal::valueOf).toList(), region(rs),
					stops.getOrDefault(rs.getObject("id", UUID.class), List.of())))
			.list();
	}

	/** UC-12: by name, except that places reported closed come last. */
	public List<ServiceCard> services(Lang lang) {
		Map<UUID, List<Source>> sources = sources(Kind.SERVICE);
		return jdbc.sql("select " + CARD + REGION + LOCALITY + position("p") + " p.*," + PHOTO
				+ " from public_item i join service_listing p on p.content_id = i.id" + LOCATED + COVER + """
				\swhere i.locale = ? order by p.operating_status = 'REPORTED_CLOSED', unaccent(lower(p.name)), i.id""")
			.param(lang.name())
			.query((rs, row) -> new ServiceCard(rs.getObject("id", UUID.class), rs.getString("name"), rs.getString("summary"),
					ServiceCategory.valueOf(rs.getString("category")), code(Subtype.class, rs.getString("subtype")), region(rs),
					locality(rs), position(rs), rs.getString("address"), rs.getString("phone"), rs.getString("website"),
					rs.getObject("rents_motorbike", Boolean.class), number(rs, "price_min"), number(rs, "price_max"),
					code(PriceUnit.class, rs.getString("price_unit")), OperatingStatus.valueOf(rs.getString("operating_status")),
					rs.getObject("checked_at", LocalDate.class), sources.getOrDefault(rs.getObject("id", UUID.class), List.of()), photo(rs)))
			.list();
	}

	public boolean localityExists(String code) {
		return jdbc.sql("select exists (select 1 from public_locality where code = ?)").param(code).query(Boolean.class).single();
	}

	public List<TransportRoute> transportRoutes(Lang lang) {
		Map<UUID, List<Source>> sources = sources(Kind.SERVICE);
		return jdbc.sql("select r.*, r.departure_times::text[] as times, s.name, s.phone, s.website, s.operating_status, i.checked_at, "
				+ text("r.origin", lang) + " as origin, " + text("r.destination", lang) + " as destination, "
				+ text("r.pickup_note", lang) + """
				\sas pickup_note from public_item i join service_listing s on s.content_id = i.id
				 join transport_route r on r.service_id = i.id where i.locale = ?
				 order by s.operating_status = 'REPORTED_CLOSED', unaccent(lower(s.name)), origin, destination, r.id""")
			.param(lang.name())
			.query((rs, row) -> new TransportRoute(rs.getObject("service_id", UUID.class), rs.getString("name"),
					rs.getString("phone"), rs.getString("website"), rs.getString("origin"), rs.getString("destination"),
					rs.getString("vehicle_type"), number(rs, "duration_min"), number(rs, "duration_max"), number(rs, "price_min"),
					number(rs, "price_max"), texts(rs, "times").stream().map(LocalTime::parse).toList(), rs.getString("pickup_note"),
					OperatingStatus.valueOf(rs.getString("operating_status")), rs.getObject("checked_at", LocalDate.class),
					sources.getOrDefault(rs.getObject("service_id", UUID.class), List.of())))
			.list();
	}

	public List<GuideCard> guides(Lang lang) {
		return jdbc.sql("select " + CARD + "d.topic," + PHOTO + " from public_item i join guide d on d.content_id = i.id" + COVER
				+ " where i.locale = ? order by unaccent(lower(i.title)), i.id").param(lang.name())
			.query((rs, row) -> new GuideCard(card(rs), Topic.valueOf(rs.getString("topic")))).list();
	}

	public List<Month> months(UUID guide, Lang lang) {
		return jdbc.sql("select n.*, " + text("n.weather", lang) + " as weather, " + text("n.highlight", lang)
				+ " as highlight from month_note n where n.content_id = ? order by n.month").param(guide)
			.query((rs, row) -> new Month(rs.getInt("month"), number(rs, "temp_min"), number(rs, "temp_max"),
					rs.getString("weather"), rs.getString("highlight"), code(CrowdLevel.class, rs.getString("crowd_level"))))
			.list();
	}

	/**
	 * UC-30: every word has to occur somewhere, with or without accents; matches in the name come first.
	 * An itinerary belongs to every region it passes through, as on the page of the region.
	 * @param q words separated by single spaces
	 */
	public List<SearchGroup> search(String q, Lang lang, Kind kind, String regionCode, int limit) {
		Map<Kind, List<SearchHit>> hits = new EnumMap<>(Kind.class);
		Map<Kind, Integer> totals = new EnumMap<>(Kind.class);
		jdbc.sql("""
				with q as (select unaccent(lower(cast(:q as text))) as phrase),
				item as (
				    select i.id, i.kind, case when i.kind <> 'SERVICE' then i.slug end as slug, coalesce(s.name, i.title) as title,
				           i.summary, s.category, s.operating_status, g.code as region_code, g.slug as region_slug, g.name as region_name,
				           unaccent(lower(coalesce(s.name, i.title))) as name,
				           unaccent(lower(concat_ws(' ', i.title, i.summary, s.name, r.name_vi, r.name_en, v.name_vi, v.name_en))) as txt
				    from public_item i
				    left join place p on p.content_id = i.id
				    left join service_listing s on s.content_id = i.id
				    left join region own on own.content_id = i.id
				    left join region r on r.id = coalesce(p.region_id, s.region_id, own.id)
				    left join public_region g on g.id = r.id and g.locale = i.locale
				    left join locality v on v.id = coalesce(p.locality_id, s.locality_id)
				    where i.locale = :lang and (cast(:kind as text) is null or i.kind = :kind)
				      and (cast(:region as text) is null or r.code = :region
				           or exists (select 1 from itinerary_day d left join itinerary_stop z on z.day_id = d.id
				                      left join public_item zi on zi.id = z.place_id and zi.locale = i.locale
				                      left join place zp on zp.content_id = zi.id
				                      join region zr on zr.id in (d.overnight_region_id, zp.region_id)
				                      where d.itinerary_id = i.id and zr.code = :region))),
				hit as (
				    select item.*, count(*) over (partition by kind) as total,
				           row_number() over (partition by kind order by case
				               when strpos(name, phrase) > 0 then 0
				               when not exists (select 1 from unnest(string_to_array(phrase, ' ')) w where strpos(name, w) = 0) then 1
				               else 2 end, name, id) as place_in_kind
				    from item cross join q
				    where not exists (select 1 from unnest(string_to_array(phrase, ' ')) w where strpos(txt, w) = 0))
				select * from hit where place_in_kind <= :limit order by kind, place_in_kind""")
			.param("q", q).param("lang", lang.name()).param("kind", kind == null ? null : kind.name()).param("region", regionCode)
			.param("limit", limit).query((RowCallbackHandler) rs -> {
				Kind found = Kind.valueOf(rs.getString("kind"));
				totals.put(found, rs.getInt("total"));
				hits.computeIfAbsent(found, k -> new ArrayList<>()).add(new SearchHit(rs.getObject("id", UUID.class),
						rs.getString("slug"), rs.getString("title"), rs.getString("summary"), region(rs),
						code(ServiceCategory.class, rs.getString("category")),
						code(OperatingStatus.class, rs.getString("operating_status"))));
			});
		return hits.entrySet().stream().map(e -> new SearchGroup(e.getKey(), totals.get(e.getKey()), e.getValue())).toList();
	}

	/** Services are left out: they have no page of their own. */
	public List<SitemapEntry> sitemap() {
		Map<UUID, SitemapEntry> entries = new LinkedHashMap<>();
		jdbc.sql("select id, kind, locale, slug, published_at from public_item where kind <> 'SERVICE' order by kind, id, locale")
			.query((RowCallbackHandler) rs -> {
				UUID id = rs.getObject("id", UUID.class);
				if (!entries.containsKey(id)) {
					entries.put(id, new SitemapEntry(Kind.valueOf(rs.getString("kind")), new LinkedHashMap<>(),
							rs.getObject("published_at", OffsetDateTime.class)));
				}
				entries.get(id).slugs().put(rs.getString("locale"), rs.getString("slug"));
			});
		return List.copyOf(entries.values());
	}

	/** FR-WEB-04, UC-17: every photo on show in this language, once. */
	public List<Photo> photoCredits(Lang lang) {
		return jdbc.sql("select * from (select distinct on (ph.id) " + PHOTO + """
				\sfrom public_photo ph join public_item i on i.id = ph.content_id and i.locale = ph.locale
				 where ph.locale = ? order by ph.id, ph.content_id) x order by unaccent(lower(photo_author)), photo_id""")
			.param(lang.name()).query((rs, row) -> photo(rs)).list();
	}

	/** The column for this language, from a pair such as note_vi and note_en. */
	private static String text(String column, Lang lang) {
		return column + "_" + lang.name();
	}

	private static String position(String table) {
		return " ST_Y(%1$s.location::geometry) as lat, ST_X(%1$s.location::geometry) as lng, ".formatted(table);
	}

	private static Card card(ResultSet rs) throws SQLException {
		return new Card(rs.getObject("id", UUID.class), rs.getString("slug"), rs.getString("title"), rs.getString("summary"),
				rs.getObject("checked_at", LocalDate.class), photo(rs));
	}

	private static Photo photo(ResultSet rs) throws SQLException {
		UUID id = rs.getObject("photo_id", UUID.class);
		return id == null ? null : new Photo(id, "/api/v1/photos/" + id, "/api/v1/photos/" + id + "/thumb", rs.getInt("photo_width"),
				rs.getInt("photo_height"), rs.getString("photo_alt"), rs.getString("photo_caption"),
				rs.getBoolean("photo_illustrative"), rs.getString("photo_author"), rs.getString("photo_license"),
				rs.getString("photo_source_url"));
	}

	private static Region region(ResultSet rs) throws SQLException {
		String code = rs.getString("region_code");
		return code == null ? null : new Region(code, rs.getString("region_slug"), rs.getString("region_name"));
	}

	private static Locality locality(ResultSet rs) throws SQLException {
		String code = rs.getString("locality_code");
		return code == null ? null : new Locality(code, rs.getString("locality_name"));
	}

	private static Position position(ResultSet rs) throws SQLException {
		Double lat = rs.getObject("lat", Double.class);
		return lat == null ? null : new Position(lat, rs.getDouble("lng"));
	}

	private static Integer number(ResultSet rs, String column) throws SQLException {
		return rs.getObject(column, Integer.class);
	}

	private static <E extends Enum<E>> E code(Class<E> type, String name) {
		return name == null ? null : Enum.valueOf(type, name);
	}

	private static List<String> texts(ResultSet rs, String column) throws SQLException {
		return Arrays.asList((String[]) rs.getArray(column).getArray());
	}

}
