package vn.hagiang.content.service;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import vn.hagiang.common.NotPublicException;
import vn.hagiang.common.PublicCache;
import vn.hagiang.content.domain.Codes.Kind;
import vn.hagiang.content.domain.Codes.OperatingStatus;
import vn.hagiang.content.domain.Codes.PlaceCategory;
import vn.hagiang.content.domain.Codes.ServiceCategory;
import vn.hagiang.content.domain.Codes.Subtype;
import vn.hagiang.content.domain.Codes.Topic;
import vn.hagiang.content.domain.ContentMovedException;
import vn.hagiang.content.domain.Lang;
import vn.hagiang.content.domain.Slugs;
import vn.hagiang.content.dto.PublicViews.Article;
import vn.hagiang.content.dto.PublicViews.Feature;
import vn.hagiang.content.dto.PublicViews.FeatureCollection;
import vn.hagiang.content.dto.PublicViews.FeatureProperties;
import vn.hagiang.content.dto.PublicViews.GuideCard;
import vn.hagiang.content.dto.PublicViews.GuideDetail;
import vn.hagiang.content.dto.PublicViews.Guides;
import vn.hagiang.content.dto.PublicViews.Itineraries;
import vn.hagiang.content.dto.PublicViews.ItineraryCard;
import vn.hagiang.content.dto.PublicViews.ItineraryDetail;
import vn.hagiang.content.dto.PublicViews.NearbyPlace;
import vn.hagiang.content.dto.PublicViews.NearbyService;
import vn.hagiang.content.dto.PublicViews.PhotoCredits;
import vn.hagiang.content.dto.PublicViews.PlaceCard;
import vn.hagiang.content.dto.PublicViews.PlaceDetail;
import vn.hagiang.content.dto.PublicViews.PlacePage;
import vn.hagiang.content.dto.PublicViews.Places;
import vn.hagiang.content.dto.PublicViews.Point;
import vn.hagiang.content.dto.PublicViews.Position;
import vn.hagiang.content.dto.PublicViews.RegionCard;
import vn.hagiang.content.dto.PublicViews.RegionDetail;
import vn.hagiang.content.dto.PublicViews.Regions;
import vn.hagiang.content.dto.PublicViews.SearchResults;
import vn.hagiang.content.dto.PublicViews.ServiceCard;
import vn.hagiang.content.dto.PublicViews.Services;
import vn.hagiang.content.dto.PublicViews.Sitemap;
import vn.hagiang.content.dto.PublicViews.TransportRoutes;
import vn.hagiang.content.repository.PublicContentRepository;

/**
 * HG-07: published content for visitors. The province has a few hundred items, so whole lists are cached
 * per language and filtered here; that keeps the number of cache keys small whatever visitors ask for.
 * UC-01 A4: a filter that makes no sense is ignored, not an error.
 */
@Service
public class PublicContentService {

	static final int PAGE_SIZE = 24;

	private static final int NEARBY = 6;

	/** D-29. */
	private static final int NEARBY_METRES = 20_000;

	private static final int MIN_QUERY = 2;

	private static final int MAX_QUERY = 100;

	private static final int HITS_PER_KIND = 20;

	private static final int HITS_OF_ONE_KIND = 100;

	private final PublicContentRepository contents;

	private final MarkdownRenderer markdown;

	private final PublicCache cache;

	/** Several queries make up one answer; all of them see the same moment. */
	private final TransactionTemplate snapshot;

	PublicContentService(PublicContentRepository contents, MarkdownRenderer markdown, PublicCache cache,
			PlatformTransactionManager transactions) {
		this.contents = contents;
		this.markdown = markdown;
		this.cache = cache;
		this.snapshot = new TransactionTemplate(transactions);
		this.snapshot.setReadOnly(true);
		this.snapshot.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
	}

	/** FR-WEB-05, UC-10: all seven regions; those without a public introduction have no article. */
	public Regions regions(Lang lang) {
		return cached("regions", lang, Regions.class, () -> new Regions(contents.regions(lang)));
	}

	/** FR-REGION-01, UC-11. */
	public RegionDetail region(Lang lang, String slug) {
		return detail(Kind.REGION, lang, slug, RegionDetail.class, article -> {
			RegionCard card = contents.regions(lang).stream().filter(r -> article.slug().equals(r.region().slug())).findFirst()
				.orElseThrow(NotPublicException::new);
			String code = card.region().code();
			List<ServiceCard> services = contents.services(lang).stream().filter(s -> s.region().code().equals(code))
				.filter(s -> s.operatingStatus() != OperatingStatus.REPORTED_CLOSED).toList();
			return new RegionDetail(card.region(), card.position(), article,
					(int) contents.places(lang).stream().filter(p -> p.region().code().equals(code)).count(),
					(int) services.stream().filter(s -> s.category() == ServiceCategory.STAY).count(),
					(int) services.stream().filter(s -> s.category() == ServiceCategory.FOOD).count(),
					contents.itineraries(lang).stream()
						.filter(i -> i.regions().stream().anyMatch(r -> r.code().equals(code))).toList());
		});
	}

	/** FR-PLACE-01, UC-01. */
	public PlacePage places(Lang lang, String region, String category, String page) {
		String regionCode = knownRegion(lang, region);
		PlaceCategory wanted = parse(PlaceCategory.class, category);
		List<PlaceCard> found = allPlaces(lang).filter(p -> regionCode == null || p.region().code().equals(regionCode))
			.filter(p -> wanted == null || p.category() == wanted).toList();
		int pages = Math.max(1, Math.ceilDiv(found.size(), PAGE_SIZE));
		int number = number(page, pages, 1);
		return new PlacePage(found.stream().skip((long) (number - 1) * PAGE_SIZE).limit(PAGE_SIZE).toList(), number, pages,
				found.size());
	}

	/** FR-PLACE-02, UC-01. */
	public PlaceDetail place(Lang lang, String slug) {
		return detail(Kind.PLACE, lang, slug, PlaceDetail.class, article -> {
			Map<UUID, PlaceCard> places = contents.places(lang).stream().collect(Collectors.toMap(p -> p.article().id(), Function.identity()));
			Map<UUID, ServiceCard> services = contents.services(lang).stream()
				.collect(Collectors.toMap(ServiceCard::id, Function.identity()));
			PlaceCard card = places.get(article.id());
			if (card == null) {
				throw new NotPublicException();
			}
			return new PlaceDetail(article, card.category(), card.region(), card.locality(), card.position(),
					contents.placeAddress(article.id()), card.visitMinutesMin(), card.visitMinutesMax(),
					contents.nearby(article.id(), Kind.PLACE, lang, NEARBY, NEARBY_METRES).entrySet().stream()
						.filter(e -> places.containsKey(e.getKey())).map(e -> new NearbyPlace(places.get(e.getKey()), e.getValue()))
						.toList(),
					contents.nearby(article.id(), Kind.SERVICE, lang, NEARBY, NEARBY_METRES).entrySet().stream()
						.filter(e -> services.containsKey(e.getKey()))
						.map(e -> new NearbyService(services.get(e.getKey()), e.getValue())).toList());
		});
	}

	/** FR-ITIN-01, UC-02. */
	public Itineraries itineraries(Lang lang, String days) {
		Itineraries all = cached("itineraries", lang, Itineraries.class, () -> new Itineraries(contents.itineraries(lang)));
		int wanted = number(days, 1000, 0);
		return wanted == 0 ? all : new Itineraries(all.items().stream().filter(i -> i.days() == wanted).toList());
	}

	/** FR-ITIN-02, UC-02. */
	public ItineraryDetail itinerary(Lang lang, String slug) {
		return detail(Kind.ITINERARY, lang, slug, ItineraryDetail.class, article -> {
			ItineraryCard card = contents.itineraries(lang).stream().filter(i -> i.article().id().equals(article.id()))
				.findFirst().orElseThrow(NotPublicException::new);
			return new ItineraryDetail(article, card.days(), card.difficulty(), card.distanceKm(), contents.path(article.id()),
					card.regions(), contents.schedule(article.id(), lang));
		});
	}

	/** FR-SVC-01, UC-12. */
	public Services services(Lang lang, String region, String locality, String category, String subtype) {
		Services all = cached("services", lang, Services.class, () -> new Services(contents.services(lang)));
		String regionCode = knownRegion(lang, region);
		String wantedLocality = code(locality);
		// A village without services gives an empty list; only a village that does not exist is ignored.
		boolean knownLocality = wantedLocality != null && contents.localityExists(wantedLocality);
		ServiceCategory wantedCategory = parse(ServiceCategory.class, category);
		Subtype wantedSubtype = parse(Subtype.class, subtype);
		return new Services(all.items().stream().filter(s -> regionCode == null || s.region().code().equals(regionCode))
			.filter(s -> !knownLocality || s.locality() != null && s.locality().code().equals(wantedLocality))
			.filter(s -> wantedCategory == null || s.category() == wantedCategory)
			.filter(s -> wantedSubtype == null || s.subtype() == wantedSubtype).toList());
	}

	/** FR-SVC-03, UC-13. Towns are typed by editors, so they are compared without accents and case. */
	public TransportRoutes transportRoutes(Lang lang, String origin, String destination) {
		TransportRoutes all = cached("transport-routes", lang, TransportRoutes.class,
				() -> new TransportRoutes(contents.transportRoutes(lang)));
		String from = town(origin);
		String to = town(destination);
		return new TransportRoutes(all.items().stream().filter(r -> from == null || from.equals(Slugs.from(r.origin())))
			.filter(r -> to == null || to.equals(Slugs.from(r.destination()))).toList());
	}

	/** FR-GUIDE-01, UC-14. */
	public Guides guides(Lang lang, String topic) {
		Guides all = cached("guides", lang, Guides.class, () -> new Guides(contents.guides(lang)));
		Topic wanted = parse(Topic.class, topic);
		return wanted == null ? all : new Guides(all.items().stream().filter(g -> g.topic() == wanted).toList());
	}

	/** FR-GUIDE-02, UC-14. */
	public GuideDetail guide(Lang lang, String slug) {
		return detail(Kind.GUIDE, lang, slug, GuideDetail.class, article -> {
			GuideCard card = contents.guides(lang).stream().filter(g -> g.article().id().equals(article.id())).findFirst()
				.orElseThrow(NotPublicException::new);
			return new GuideDetail(article, card.topic(), contents.months(article.id(), lang));
		});
	}

	/** FR-MAP-01, UC-15. Items without a position are only in the lists (UC-12 A2). */
	public FeatureCollection mapFeatures(Lang lang, String bbox) {
		double[] box = box(bbox);
		Stream<Feature> places = allPlaces(lang).filter(p -> inside(p.position(), box))
			.map(p -> feature(p.article().id(), p.position(), new FeatureProperties(Kind.PLACE, p.category().name(),
					p.article().title(), p.article().slug(), p.region(), null, p.article().checkedAt())));
		Stream<Feature> services = services(lang, null, null, null, null).items().stream().filter(s -> inside(s.position(), box))
			.map(s -> feature(s.id(), s.position(),
					new FeatureProperties(Kind.SERVICE, s.category().name(), s.name(), null, s.region(), s.operatingStatus(), s.checkedAt())));
		return new FeatureCollection("FeatureCollection", Stream.concat(places, services).toList());
	}

	/** FR-WEB-06, UC-30. Not cached: every visitor types something else. */
	public SearchResults search(Lang lang, String q, String kind, String region) {
		String words = Normalizer.normalize(q == null ? "" : q, Normalizer.Form.NFC).replaceAll("[\\s\\p{Z}\\p{C}]+", " ").strip();
		if (words.codePointCount(0, words.length()) < MIN_QUERY) {
			return new SearchResults(true, List.of());
		}
		if (words.length() > MAX_QUERY) {
			words = words.substring(0, words.offsetByCodePoints(0, words.codePointCount(0, MAX_QUERY))).strip();
		}
		Kind wanted = parse(Kind.class, kind);
		return new SearchResults(false,
				contents.search(words, lang, wanted, knownRegion(lang, region), wanted == null ? HITS_PER_KIND : HITS_OF_ONE_KIND));
	}

	/** FR-WEB-02, UC-19. */
	public Sitemap sitemap() {
		return cache.get("sitemap", Sitemap.class, () -> new Sitemap(contents.sitemap()));
	}

	/** FR-WEB-04, UC-17. */
	public PhotoCredits photoCredits(Lang lang) {
		return cached("photo-credits", lang, PhotoCredits.class, () -> new PhotoCredits(contents.photoCredits(lang)));
	}

	private Stream<PlaceCard> allPlaces(Lang lang) {
		return cached("places", lang, Places.class, () -> new Places(contents.places(lang))).items().stream();
	}

	private <T> T cached(String name, Lang lang, Class<T> type, Supplier<T> loader) {
		return cache.get(name + ":" + lang, type, () -> snapshot.execute(status -> loader.get()));
	}

	/**
	 * Pages that do not exist are not cached: the loader throws before anything is stored. The loader reads lists
	 * from the database, not from the cache: inside this snapshot it could store old data as if it were new.
	 */
	private <T> T detail(Kind kind, Lang lang, String slug, Class<T> type, Function<Article, T> assemble) {
		if (!Slugs.isValid(slug)) {
			throw new NotPublicException();
		}
		return cached(kind + ":" + slug, lang, type, () -> {
			UUID id = contents.findId(kind, lang, slug).orElseThrow(() -> contents.findNewSlug(kind, lang, slug)
				.<RuntimeException>map(current -> new ContentMovedException(lang, current)).orElseGet(NotPublicException::new));
			return assemble.apply(contents.article(id, lang, markdown::toHtml));
		});
	}

	private String knownRegion(Lang lang, String region) {
		if (region == null) {
			return null;
		}
		String wanted = code(region);
		return regions(lang).items().stream().map(r -> r.region().code()).filter(c -> c.equals(wanted)).findFirst().orElse(null);
	}

	/** Addresses may spell a code as "vehicle-rental". */
	private static String code(String value) {
		return value == null ? null : value.strip().replace('-', '_').toUpperCase(Locale.ROOT);
	}

	private static <E extends Enum<E>> E parse(Class<E> type, String value) {
		String wanted = code(value);
		return Arrays.stream(type.getEnumConstants()).filter(e -> e.name().equals(wanted)).findFirst().orElse(null);
	}

	/** @return fallback unless the text is a whole number from 1 to max */
	private static int number(String text, int max, int fallback) {
		if (text == null || !text.matches("[0-9]{1,9}")) {
			return fallback;
		}
		int value = Integer.parseInt(text);
		return value >= 1 && value <= max ? value : fallback;
	}

	private static String town(String text) {
		return text == null || text.isBlank() ? null : Slugs.from(text.substring(0, Math.min(text.length(), MAX_QUERY)));
	}

	/** West, south, east, north; null when the text is anything else. */
	private static double[] box(String text) {
		try {
			double[] box = text == null ? new double[0] : Arrays.stream(text.split(",", 5)).mapToDouble(Double::parseDouble).toArray();
			return box.length == 4 && box[0] <= box[2] && box[1] <= box[3] ? box : null;
		}
		catch (NumberFormatException ex) {
			return null;
		}
	}

	private static boolean inside(Position p, double[] box) {
		return p != null && (box == null || p.lng() >= box[0] && p.lat() >= box[1] && p.lng() <= box[2] && p.lat() <= box[3]);
	}

	private static Feature feature(UUID id, Position position, FeatureProperties properties) {
		return new Feature("Feature", id, new Point("Point", List.of(position.lng(), position.lat())), properties);
	}

}
