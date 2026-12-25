package vn.hagiang.content.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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

/**
 * What the public API returns, in one language. Null means not known, never a guess. Prices, hours and
 * statuses always come with checkedAt, the day somebody last checked them.
 */
public final class PublicViews {

	private PublicViews() {
	}

	// Shared parts

	/** slug is null while the region has no public introduction, so nothing links to it (UC-11 A1). */
	public record Region(String code, String slug, String name) {
	}

	public record Locality(String code, String name) {
	}

	public record Position(double lat, double lng) {
	}

	/** Width and height are those of the original; the files have the same proportions. */
	public record Photo(UUID id, String url, String thumbUrl, int width, int height, String alt, String caption,
			boolean illustrative, String author, String license, String sourceUrl) {
	}

	/** UC-17 A1: title and url are left out for field trips and interviews, as they may name a person. */
	public record Source(SourceType type, String title, String url, LocalDate collectedAt) {
	}

	public record Section(SectionKey key, String heading, String html) {
	}

	public record Faq(String question, String answerHtml) {
	}

	/** slugs: the address in every language that has one, this one included. */
	public record Article(UUID id, String slug, String title, String summary, String html, String seoTitle,
			String seoDescription, LocalDate checkedAt, OffsetDateTime publishedAt, Map<String, String> slugs, List<Photo> photos,
			List<Section> sections, List<Faq> faqs, List<Source> sources) {
	}

	public record Card(UUID id, String slug, String title, String summary, LocalDate checkedAt, Photo photo) {
	}

	// Regions

	public record RegionCard(Region region, Position position, Card article) {
	}

	public record Regions(List<RegionCard> items) {
	}

	/** The numbers count public items; services reported closed are left out (D-28). */
	public record RegionDetail(Region region, Position position, Article article, int places, int stays, int foodPlaces,
			List<ItineraryCard> itineraries) {
	}

	// Places

	public record PlaceCard(Card article, PlaceCategory category, Region region, Locality locality, Position position,
			Integer visitMinutesMin, Integer visitMinutesMax) {
	}

	public record Places(List<PlaceCard> items) {
	}

	public record PlacePage(List<PlaceCard> items, int page, int pages, int total) {
	}

	public record PlaceDetail(Article article, PlaceCategory category, Region region, Locality locality, Position position,
			String address, Integer visitMinutesMin, Integer visitMinutesMax, List<NearbyPlace> nearbyPlaces,
			List<NearbyService> nearbyServices) {
	}

	/** Metres in a straight line, not by road. */
	public record NearbyPlace(PlaceCard place, int metres) {
	}

	public record NearbyService(ServiceCard service, int metres) {
	}

	// Itineraries

	public record ItineraryCard(Card article, int days, String difficulty, BigDecimal distanceKm, List<Region> regions) {
	}

	public record Itineraries(List<ItineraryCard> items) {
	}

	/** path is null when nobody recorded the route; do not draw one (UC-02 A2). */
	public record ItineraryDetail(Article article, int days, String difficulty, BigDecimal distanceKm, Line path,
			List<Region> regions, List<Day> schedule) {
	}

	public record Day(int day, String title, String summary, BigDecimal distanceKm, Integer travelMinutes, List<Meal> meals,
			Region overnight, List<Stop> stops) {
	}

	/**
	 * place is null for a break. It is also null, with placeHidden true, when the place is not public: then
	 * placeName is the name it last had in public, shown without a link (UC-02 A3, D-26), or null if it never was.
	 */
	public record Stop(int position, StopPlace place, boolean placeHidden, String placeName, LocalTime suggestedTime, String note, BigDecimal legDistanceKm,
			Integer legMinutes) {
	}

	public record StopPlace(UUID id, String slug, String title, PlaceCategory category, Region region, Position position) {
	}

	// Reference directory

	public record ServiceCard(UUID id, String name, String summary, ServiceCategory category, Subtype subtype, Region region,
			Locality locality, Position position, String address, String phone, String website, Boolean rentsMotorbike,
			Integer priceMin, Integer priceMax, PriceUnit priceUnit, OperatingStatus operatingStatus, LocalDate checkedAt,
			List<Source> sources, Photo photo) {
	}

	public record Services(List<ServiceCard> items) {
	}

	/** departureTimes is the timetable seen on the check date, not a list of trips one can still join. */
	public record TransportRoute(UUID serviceId, String operator, String phone, String website, String origin,
			String destination, String vehicleType, Integer durationMin, Integer durationMax, Integer priceMin, Integer priceMax,
			List<LocalTime> departureTimes, String pickupNote, OperatingStatus operatingStatus, LocalDate checkedAt,
			List<Source> sources) {
	}

	public record TransportRoutes(List<TransportRoute> items) {
	}

	// Guides

	public record GuideCard(Card article, Topic topic) {
	}

	public record Guides(List<GuideCard> items) {
	}

	/** months holds only those with data (UC-14 A2). */
	public record GuideDetail(Article article, Topic topic, List<Month> months) {
	}

	public record Month(int month, Integer tempMin, Integer tempMax, String weather, String highlight, CrowdLevel crowdLevel) {
	}

	// Map: GeoJSON, positions as longitude, latitude

	public record Line(String type, List<List<Double>> coordinates) {
	}

	public record Point(String type, List<Double> coordinates) {
	}

	/** category is a place category or a service category, depending on kind. For services slug is null, as they have no page; operatingStatus is only there for them. */
	public record FeatureProperties(Kind kind, String category, String title, String slug, Region region,
			OperatingStatus operatingStatus, LocalDate checkedAt) {
	}

	public record Feature(String type, UUID id, Point geometry, FeatureProperties properties) {
	}

	public record FeatureCollection(String type, List<Feature> features) {
	}

	// Search

	/** The slug is null for services, as they have no page; the last two are only there for them. */
	public record SearchHit(UUID id, String slug, String title, String summary, Region region, ServiceCategory serviceCategory,
			OperatingStatus operatingStatus) {
	}

	public record SearchGroup(Kind kind, int total, List<SearchHit> hits) {
	}

	/** tooShort: nothing was searched, ask for at least two characters (UC-30 A3). */
	public record SearchResults(boolean tooShort, List<SearchGroup> groups) {
	}

	// Others

	public record SitemapEntry(Kind kind, Map<String, String> slugs, OffsetDateTime lastModified) {
	}

	public record Sitemap(List<SitemapEntry> items) {
	}

	public record PhotoCredits(List<Photo> items) {
	}

}
