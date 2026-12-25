package vn.hagiang.content.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import vn.hagiang.content.domain.Codes.CrowdLevel;
import vn.hagiang.content.domain.Codes.Kind;
import vn.hagiang.content.domain.Codes.Meal;
import vn.hagiang.content.domain.Codes.OperatingStatus;
import vn.hagiang.content.domain.Codes.PlaceCategory;
import vn.hagiang.content.domain.Codes.PriceUnit;
import vn.hagiang.content.domain.Codes.SectionKey;
import vn.hagiang.content.domain.Codes.ServiceCategory;
import vn.hagiang.content.domain.Codes.Subtype;
import vn.hagiang.content.domain.Codes.Topic;

/**
 * Everything an editor can change on one item: the edit form binds to it and
 * content_revision stores it as JSON. Status, author and reviewer are left out
 * on purpose, so a form post cannot set them. Plain public fields because it is
 * only a data shape; rules live in DraftValidator.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
@JsonIgnoreProperties(ignoreUnknown = true) // snapshots outlive changes to this class
public class ContentDraft {

	public Text vi = new Text();

	public Text en = new Text();

	public LocalDate checkedAt;

	public LocalDate checkDueAt;

	public List<Section> sections = new ArrayList<>();

	public List<Faq> faqs = new ArrayList<>();

	public List<UUID> sourceIds = new ArrayList<>();

	/** In the order they are shown; the first is the main photo. */
	public List<Photo> photos = new ArrayList<>();

	/** REGION, PLACE and SERVICE. */
	public UUID regionId;

	/** PLACE and SERVICE, like the coordinates. */
	public UUID localityId;

	public Double lat;

	public Double lng;

	public Place place;

	public Itinerary itinerary;

	public Service service;

	public Guide guide;

	@JsonInclude(JsonInclude.Include.NON_EMPTY)
	@JsonIgnoreProperties(ignoreUnknown = true)
	public static class Text {

		public String slug;

		public String title;

		public String summary;

		public String body;

		public String seoTitle;

		public String seoDescription;

		public boolean ready;

		boolean blank() {
			return !ready && Stream.of(slug, title, summary, body, seoTitle, seoDescription).allMatch(Objects::isNull);
		}

	}

	@JsonInclude(JsonInclude.Include.NON_EMPTY)
	@JsonIgnoreProperties(ignoreUnknown = true)
	public static class Section {

		public SectionKey key;

		public String headingVi;

		public String bodyVi;

		public String headingEn;

		public String bodyEn;

		boolean blank() {
			return Stream.of(headingVi, bodyVi, headingEn, bodyEn).allMatch(Objects::isNull);
		}

	}

	@JsonInclude(JsonInclude.Include.NON_EMPTY)
	@JsonIgnoreProperties(ignoreUnknown = true)
	public static class Faq {

		public String questionVi;

		public String answerVi;

		public String questionEn;

		public String answerEn;

		boolean blank() {
			return Stream.of(questionVi, answerVi, questionEn, answerEn).allMatch(Objects::isNull);
		}

	}

	@JsonInclude(JsonInclude.Include.NON_EMPTY)
	@JsonIgnoreProperties(ignoreUnknown = true)
	public static class Photo {

		public UUID mediaId;

		public String altVi;

		public String altEn;

		public String captionVi;

		public String captionEn;

		/** Shown with a label saying the photo is not of the place itself. */
		public boolean illustrative;

		boolean blank() {
			return Stream.of(mediaId, altVi, altEn, captionVi, captionEn).allMatch(Objects::isNull);
		}

	}

	@JsonInclude(JsonInclude.Include.NON_EMPTY)
	@JsonIgnoreProperties(ignoreUnknown = true)
	public static class Place {

		public PlaceCategory category;

		public String addressCurrent;

		public Integer visitMinutesMin;

		public Integer visitMinutesMax;

	}

	@JsonInclude(JsonInclude.Include.NON_EMPTY)
	@JsonIgnoreProperties(ignoreUnknown = true)
	public static class Itinerary {

		public String difficulty;

		public BigDecimal distanceKm;

		/** GeoJSON LineString. Set by the upload form only, never bound from the edit form. */
		public String path;

		public List<Day> days = new ArrayList<>();

	}

	@JsonInclude(JsonInclude.Include.NON_EMPTY)
	@JsonIgnoreProperties(ignoreUnknown = true)
	public static class Day {

		public String titleVi;

		public String titleEn;

		public String summaryVi;

		public String summaryEn;

		public BigDecimal distanceKm;

		public Integer travelMinutes;

		public List<Meal> meals = new ArrayList<>();

		public UUID overnightRegionId;

		public List<Stop> stops = new ArrayList<>();

	}

	@JsonInclude(JsonInclude.Include.NON_EMPTY)
	@JsonIgnoreProperties(ignoreUnknown = true)
	public static class Stop {

		public UUID placeId;

		public LocalTime suggestedTime;

		public String noteVi;

		public String noteEn;

		public BigDecimal legDistanceKm;

		public Integer legMinutes;

		boolean blank() {
			return Stream.of(placeId, suggestedTime, noteVi, noteEn, legDistanceKm, legMinutes).allMatch(Objects::isNull);
		}

	}

	@JsonInclude(JsonInclude.Include.NON_EMPTY)
	@JsonIgnoreProperties(ignoreUnknown = true)
	public static class Service {

		public ServiceCategory category;

		public Subtype subtype;

		public String name;

		public String address;

		public String phone;

		public String website;

		public Boolean rentsMotorbike;

		public Integer priceMin;

		public Integer priceMax;

		public PriceUnit priceUnit;

		public OperatingStatus operatingStatus = OperatingStatus.UNKNOWN;

		public List<Route> routes = new ArrayList<>();

	}

	@JsonInclude(JsonInclude.Include.NON_EMPTY)
	@JsonIgnoreProperties(ignoreUnknown = true)
	public static class Route {

		public String originVi;

		public String originEn;

		public String destinationVi;

		public String destinationEn;

		public String vehicleType;

		public Integer durationMin;

		public Integer durationMax;

		public Integer priceMin;

		public Integer priceMax;

		/** As typed: "07:00, 13:30". */
		public String departureTimes;

		public String pickupNoteVi;

		public String pickupNoteEn;

		boolean blank() {
			return Stream.of(originVi, originEn, destinationVi, destinationEn, vehicleType, durationMin, durationMax, priceMin,
					priceMax, departureTimes, pickupNoteVi, pickupNoteEn).allMatch(Objects::isNull);
		}

	}

	@JsonInclude(JsonInclude.Include.NON_EMPTY)
	@JsonIgnoreProperties(ignoreUnknown = true)
	public static class Guide {

		public Topic topic;

		/** Twelve entries, January first. */
		public List<Month> months = new ArrayList<>();

	}

	@JsonInclude(JsonInclude.Include.NON_EMPTY)
	@JsonIgnoreProperties(ignoreUnknown = true)
	public static class Month {

		public Integer tempMin;

		public Integer tempMax;

		public String weatherVi;

		public String weatherEn;

		public String highlightVi;

		public String highlightEn;

		public CrowdLevel crowdLevel;

		public boolean blank() {
			return Stream.of(tempMin, tempMax, weatherVi, weatherEn, highlightVi, highlightEn, crowdLevel).allMatch(Objects::isNull);
		}

	}

	/** Drops empty rows and whatever does not belong to this kind; fills in the parts the form expects. */
	public ContentDraft normalize(Kind kind) {
		vi = vi == null ? new Text() : vi;
		en = en == null ? new Text() : en;
		sections.removeIf(s -> s == null || s.blank());
		faqs.removeIf(f -> f == null || f.blank());
		photos.removeIf(p -> p == null || p.blank());
		sourceIds = new ArrayList<>(sourceIds.stream().filter(Objects::nonNull).distinct().toList());
		boolean located = kind == Kind.PLACE || kind == Kind.SERVICE;
		if (!located) {
			localityId = null;
			lat = null;
			lng = null;
		}
		if (!located && kind != Kind.REGION) {
			regionId = null;
		}
		place = kind != Kind.PLACE ? null : place == null ? new Place() : place;
		itinerary = kind != Kind.ITINERARY ? null : itinerary == null ? new Itinerary() : itinerary;
		service = kind != Kind.SERVICE ? null : service == null ? new Service() : service;
		guide = kind != Kind.GUIDE ? null : guide == null ? new Guide() : guide;
		if (itinerary != null) {
			itinerary.distanceKm = oneDecimal(itinerary.distanceKm);
			itinerary.days.removeIf(Objects::isNull);
			for (Day day : itinerary.days) {
				day.distanceKm = oneDecimal(day.distanceKm);
				day.meals = new ArrayList<>(day.meals.stream().filter(Objects::nonNull).distinct().sorted().toList());
				day.stops.removeIf(s -> s == null || s.blank());
				day.stops.forEach(s -> s.legDistanceKm = oneDecimal(s.legDistanceKm));
			}
		}
		if (service != null) {
			service.operatingStatus = service.operatingStatus == null ? OperatingStatus.UNKNOWN : service.operatingStatus;
			service.routes.removeIf(r -> r == null || r.blank());
		}
		if (guide != null) {
			List<Month> given = guide.months;
			guide.months = new ArrayList<>(IntStream.range(0, 12)
				.mapToObj(i -> i < given.size() && given.get(i) != null ? given.get(i) : new Month()).toList());
		}
		return this;
	}

	/** Shown in lists and messages. */
	public String title() {
		return vi.title != null ? vi.title : en.title;
	}

	/** A few typed characters like 1E600000000 would round to a gigabyte of digits; the validator refuses those. */
	private static BigDecimal oneDecimal(BigDecimal value) {
		return value == null || Math.abs((long) value.scale()) > 20 ? value : value.setScale(1, RoundingMode.HALF_UP);
	}

}
