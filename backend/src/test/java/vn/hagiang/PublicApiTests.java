package vn.hagiang;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import javax.imageio.ImageIO;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import vn.hagiang.common.PublicDataChanged;

/** HG-07: what visitors can read, and that it changes together with the CMS (UC-40). */
class PublicApiTests extends CmsContentTestBase {

	Cookie publisher;

	String source;

	/** Another visitor for each test, so the rate limit counts them apart. */
	String visitor;

	/** Somewhere no other test puts anything. */
	double lat;

	double lng;

	@Autowired
	StringRedisTemplate redis;

	@Autowired
	TransactionTemplate transaction;

	@Autowired
	ApplicationEventPublisher events;

	@BeforeEach
	void prepare() throws Exception {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		publisher = signIn(user("PUBLISHER"));
		source = source("FIELD");
		visitor = "2001:db8:" + Integer.toHexString(random.nextInt(0x10000)) + ":" + Integer.toHexString(random.nextInt(0x10000)) + "::1";
		lat = 22.2 + random.nextInt(1_000_000) / 1_000_000d;
		lng = 104.3 + random.nextInt(1_000_000) / 1_000_000d;
	}

	// UC-01, UC-17, UC-19: places

	@Test
	void place_UC01_showsEverythingAVisitorNeeds() throws Exception {
		String locality = locality(region);
		UUID photo = photo();
		UUID place = published("PLACE", place("Đèo", "vi.summary", "TEST tóm tắt", "vi.body", "**TEST** <script>x</script>", "localityId",
				locality, "lat", String.valueOf(lat), "lng", String.valueOf(lng), "place.addressCurrent", "TEST địa chỉ",
				"place.visitMinutesMin", "30", "place.visitMinutesMax", "60", "sections[0].key", "TIP", "sections[0].headingVi", "TEST mẹo",
				"sections[0].bodyVi", "TEST *nội dung*", "sections[1].key", "HIGHLIGHT", "sections[1].bodyVi", "TEST nổi bật",
				"faqs[0].questionVi", "TEST hỏi", "faqs[0].answerVi", "TEST đáp", "photos[0].mediaId", photo.toString(), "photos[0].altVi",
				"TEST mô tả ảnh", "photos[0].captionVi", "TEST chú thích", "photos[0].illustrative", "true"));
		api("/places/" + slug(place, "vi")).andExpect(status().isOk())
			.andExpect(jsonPath("$.article.title").value("TEST Đèo " + tag))
			.andExpect(jsonPath("$.article.summary").value("TEST tóm tắt"))
			.andExpect(jsonPath("$.article.html").value("<p><strong>TEST</strong> x</p>\n"))
			.andExpect(jsonPath("$.article.checkedAt").value("2026-12-01"))
			.andExpect(jsonPath("$.article.slugs.length()").value(1))
			.andExpect(jsonPath("$.article.slugs.vi").value(slug(place, "vi")))
			.andExpect(jsonPath("$.article.sections[0].key").value("HIGHLIGHT"))
			.andExpect(jsonPath("$.article.sections[1].html").value("<p>TEST <em>nội dung</em></p>\n"))
			.andExpect(jsonPath("$.article.faqs[0].question").value("TEST hỏi"))
			.andExpect(jsonPath("$.article.photos[0].url").value("/api/v1/photos/" + photo))
			.andExpect(jsonPath("$.article.photos[0].alt").value("TEST mô tả ảnh"))
			.andExpect(jsonPath("$.article.photos[0].author").value("TEST tác giả " + tag))
			.andExpect(jsonPath("$.article.photos[0].license").value("TEST giấy phép"))
			.andExpect(jsonPath("$.article.photos[0].illustrative").value(true))
			.andExpect(jsonPath("$.category").value("PASS"))
			.andExpect(jsonPath("$.region.code").value("DONG_VAN"))
			.andExpect(jsonPath("$.region.name").value("Đồng Văn"))
			.andExpect(jsonPath("$.locality.name").value("TEST Làng " + tag))
			.andExpect(jsonPath("$.position.lat").value(lat))
			.andExpect(jsonPath("$.address").value("TEST địa chỉ"))
			.andExpect(jsonPath("$.visitMinutesMax").value(60));
	}

	@Test
	void place_UC17_A1_neverNamesThePeopleBehindASource() throws Exception {
		String official = source("OFFICIAL");
		UUID place = published("PLACE", place("Nguồn", "sourceIds[1]", official, "sourceIds[2]", source("INTERVIEW")));
		String body = api("/places/" + slug(place, "vi")).andExpect(jsonPath("$.article.sources.length()").value(3))
			.andExpect(jsonPath("$.article.sources[0].type").value("OFFICIAL"))
			.andExpect(jsonPath("$.article.sources[0].title").value("TEST nguồn OFFICIAL " + tag))
			.andExpect(jsonPath("$.article.sources[0].url").value("https://example.test/")).andReturn().getResponse().getContentAsString();
		assertThat(body).contains("INTERVIEW", "FIELD").doesNotContain("người thu thập", "nguồn INTERVIEW", "nguồn FIELD");
	}

	@Test
	void place_UC01_A2_doesNotSayThatHiddenContentExists() throws Exception {
		UUID draft = create("PLACE", ready(place("Nháp")));
		UUID gone = published("PLACE", place("Đã gỡ"));
		unpublish(gone);
		String unknown = api("/places/khong-co-" + tag).andExpect(status().isNotFound())
			.andExpect(content().contentType("application/problem+json")).andReturn().getResponse().getContentAsString();
		for (UUID hidden : List.of(draft, gone)) {
			String slug = slug(hidden, "vi");
			assertThat(api("/places/" + slug).andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString()
				.replace(slug, "khong-co-" + tag)).isEqualTo(unknown);
		}
		assertThat(titles("/places?category=pass", "$.items[*].article.title")).doesNotContain("TEST Nháp " + tag, "TEST Đã gỡ " + tag);
		api("/places/KHONG..HOP-LE").andExpect(status().isNotFound());
	}

	@Test
	void place_UC01_A3_isOnlyThereInLanguagesThatAreReady() throws Exception {
		String[] fields = place("Hai tiếng", "en.title", "TEST Two " + tag);
		UUID one = published("PLACE", fields);
		api("/places/" + slug(one, "en"), "en").andExpect(status().isNotFound());
		UUID both = published("PLACE", place("Đủ hai tiếng", "en.title", "TEST Both " + tag, "en.ready", "true"));
		api("/places/" + slug(both, "en"), "en").andExpect(jsonPath("$.article.title").value("TEST Both " + tag))
			.andExpect(jsonPath("$.region.name").value("Dong Van"))
			.andExpect(jsonPath("$.article.slugs.vi").value(slug(both, "vi")));
	}

	@Test
	void places_UC01_filterAndPage() throws Exception {
		published("PLACE", place("Đèo lọc"));
		published("PLACE", place("Chợ lọc", "place.category", "MARKET"));
		assertThat(allPlaces("&region=dong-van&category=pass")).contains("TEST Đèo lọc " + tag).doesNotContain("TEST Chợ lọc " + tag);
		assertThat(allPlaces("&region=MEO_VAC")).doesNotContain("TEST Đèo lọc " + tag);
	}

	@Test
	void places_UC01_comeInPagesOf24() throws Exception {
		for (int i = 0; i < 25; i++) {
			published("PLACE", place("Trang " + i, "place.category", "CAVE"));
		}
		String filter = "/places?category=cave";
		int total = JsonPath.<Integer>read(api(filter).andReturn().getResponse().getContentAsString(), "$.total");
		assertThat(total).isGreaterThanOrEqualTo(25);
		List<String> all = new ArrayList<>(titles(filter, "$.items[*].article.id"));
		assertThat(all).hasSize(24);
		api(filter + "&page=2").andExpect(jsonPath("$.page").value(2)).andExpect(jsonPath("$.pages").value(Math.ceilDiv(total, 24)));
		all.addAll(titles(filter + "&page=2", "$.items[*].article.id"));
		assertThat(all).hasSize(Math.min(48, total)).doesNotHaveDuplicates();
		// UC-30: a group shows 20, the group on its own shows more; total always tells how many there are.
		api("/search?q=" + tag).andExpect(jsonPath("$.groups[0].total").value(25)).andExpect(jsonPath("$.groups[0].hits.length()").value(20));
		api("/search?kind=place&q=" + tag).andExpect(jsonPath("$.groups[0].hits.length()").value(25));
	}

	@ParameterizedTest
	@ValueSource(strings = { "region=x", "category=x", "page=x", "page=0", "page=-1", "page=99999999999", "page=999", "region=", "page=" })
	void places_UC01_A4_ignoreWhatMakesNoSense(String filter) throws Exception {
		published("PLACE", place("Bỏ qua"));
		String plain = api("/places").andReturn().getResponse().getContentAsString();
		api("/places?" + filter).andExpect(status().isOk()).andExpect(content().json(plain));
	}

	@Test
	void place_UC01_listsWhatIsNear() throws Exception {
		UUID here = published("PLACE", at(place("Ở đây"), 0));
		UUID near = published("PLACE", at(place("Gần"), 0.0001));
		UUID far = published("PLACE", at(place("Xa"), 0.19)); // 21 km
		UUID edge = published("SERVICE", at(service("FOOD", "TEST quán xa " + tag), 0.17)); // 19 km
		UUID stay = published("SERVICE", at(service("STAY", "TEST nhà nghỉ " + tag), 0.0002));
		UUID closed = published("SERVICE", at(service("STAY", "TEST đã đóng " + tag, "service.operatingStatus", "REPORTED_CLOSED"), 0.0001));
		String body = api("/places/" + slug(here, "vi")).andExpect(jsonPath("$.nearbyPlaces[0].place.article.id").value(near.toString()))
			.andExpect(jsonPath("$.nearbyPlaces[0].metres").value(11))
			.andExpect(jsonPath("$.nearbyServices[0].service.id").value(stay.toString())).andReturn().getResponse().getContentAsString();
		assertThat(body).doesNotContain(closed.toString(), far.toString()).contains(edge.toString());
	}

	@Test
	void slug_UC19_A1_oldAddressLeadsToTheNewOne() throws Exception {
		UUID place = published("PLACE", place("Đổi", "vi.slug", "test-cu-" + tag));
		String[] changed = ready(place("Đổi", "vi.slug", "test-moi-" + tag));
		save(place, 0, changed);
		submit(place, 1);
		publish(place, 1);
		api("/places/test-cu-" + tag).andExpect(status().isMovedPermanently())
			.andExpect(header().string("Location", "test-moi-" + tag + "?locale=vi"));
		api("/places/test-cu-" + tag, "en").andExpect(status().isNotFound());
		unpublish(place);
		api("/places/test-cu-" + tag).andExpect(status().isNotFound());
	}

	// UC-02, UC-11

	@Test
	void itinerary_UC02_showsDaysAndHidesPlacesThatAreGone() throws Exception {
		UUID stays = published("PLACE", at(place("Điểm còn"), 0));
		UUID goes = published("PLACE", place("Điểm gỡ"));
		UUID trip = published("ITINERARY", "vi.title", "TEST lịch " + tag, "itinerary.difficulty", "TEST khó", "itinerary.distanceKm", "100.5",
				"itinerary.days[0].titleVi", "TEST ngày 1", "itinerary.days[0].meals", "LUNCH", "itinerary.days[0].overnightRegionId",
				regionId("MEO_VAC"), "itinerary.days[0].stops[0].placeId", goes.toString(), "itinerary.days[0].stops[0].noteVi", "TEST ghi chú",
				"itinerary.days[1].stops[0].noteVi", "TEST ăn trưa", "itinerary.days[0].stops[1].placeId", stays.toString(), "itinerary.days[0].stops[1].suggestedTime", "08:30",
				"itinerary.days[0].stops[1].legDistanceKm", "12.5", "itinerary.days[1].titleVi", "TEST ngày 2");
		String url = "/itineraries/" + slug(trip, "vi");
		api(url).andExpect(jsonPath("$.schedule[0].stops[0].place.title").value("TEST Điểm gỡ " + tag));
		unpublish(goes);
		api(url).andExpect(jsonPath("$.days").value(2)).andExpect(jsonPath("$.distanceKm").value(100.5))
			.andExpect(jsonPath("$.path").isEmpty())
			.andExpect(jsonPath("$.regions[*].code").value(contains("DONG_VAN", "MEO_VAC")))
			.andExpect(jsonPath("$.schedule[0].meals[0]").value("LUNCH"))
			.andExpect(jsonPath("$.schedule[0].overnight.name").value("Mèo Vạc"))
			.andExpect(jsonPath("$.schedule[0].stops[0].position").value(1))
			.andExpect(jsonPath("$.schedule[0].stops[0].place").isEmpty())
			.andExpect(jsonPath("$.schedule[0].stops[0].note").value("TEST ghi chú"))
			.andExpect(jsonPath("$.schedule[0].stops[1].place.slug").value(slug(stays, "vi")))
			.andExpect(jsonPath("$.schedule[0].stops[1].place.position.lng").value(lng))
			.andExpect(jsonPath("$.schedule[0].stops[1].suggestedTime").value("08:30:00"))
			.andExpect(jsonPath("$.schedule[0].stops[0].placeHidden").value(true))
			.andExpect(jsonPath("$.schedule[0].stops[0].placeName").value("TEST Điểm gỡ " + tag))
			.andExpect(jsonPath("$.schedule[1].stops[0].placeName").isEmpty())
			.andExpect(jsonPath("$.schedule[0].stops[1].placeHidden").value(false))
			.andExpect(jsonPath("$.schedule[1].stops[0].placeHidden").value(false));
		for (String passed : List.of("dong-van", "meo-vac")) {
			api("/search?kind=itinerary&region=" + passed + "&q=" + tag).andExpect(jsonPath("$.groups[0].total").value(1));
		}
		api("/search?kind=itinerary&region=quan-ba&q=" + tag).andExpect(jsonPath("$.groups.length()").value(0));
		assertThat(titles("/itineraries?days=2", "$.items[*].article.title")).contains("TEST lịch " + tag);
		assertThat(titles("/itineraries?days=3", "$.items[*].article.title")).doesNotContain("TEST lịch " + tag);
		assertThat(titles("/itineraries?days=x", "$.items[*].article.title")).contains("TEST lịch " + tag);
	}

	@Test
	void itinerary_UC02_A3_namesOnlyWhatWasOncePublic() throws Exception {
		UUID back = published("PLACE", place("Tên cũ", "en.title", "TEST not ready " + tag));
		UUID never = create("PLACE", ready(place("Chưa từng")));
		UUID trip = published("ITINERARY", "vi.title", "TEST lịch " + tag, "en.title", "TEST trip " + tag, "en.ready", "true",
				"itinerary.days[0].stops[0].placeId", back.toString(), "itinerary.days[0].stops[1].placeId", never.toString());
		unpublish(back);
		as(publisher, () -> send("/cms/reviews/" + back + "/restore", "version", "0", "from", "0"));
		int version = Integer.parseInt(one("select version from content_item where id = ?", back));
		save(back, version, ready(place("Tên nháp mới"))).andExpect(status().is3xxRedirection());
		assertThat(title(back)).isEqualTo("TEST Tên nháp mới " + tag);
		String stops = "$.schedule[0].stops";
		api("/itineraries/" + slug(trip, "vi")).andExpect(jsonPath(stops + "[0].placeName").value("TEST Tên cũ " + tag))
			.andExpect(jsonPath(stops + "[1].placeName").isEmpty()).andExpect(jsonPath(stops + "[1].placeHidden").value(true));
		api("/itineraries/" + slug(trip, "en"), "en").andExpect(jsonPath(stops + "[0].placeName").isEmpty())
			.andExpect(jsonPath(stops + "[0].placeHidden").value(true));
	}

	@Test
	void itinerary_UC02_returnsTheRecordedRoute() throws Exception {
		UUID trip = create("ITINERARY", ready("vi.title", "TEST tuyến " + tag, "itinerary.days[0].titleVi", "TEST"));
		upload(trip, 0, "{\"type\":\"LineString\",\"coordinates\":[[104.98,22.82],[105.1,23.0]]}");
		submit(trip, 1);
		publish(trip, 1);
		api("/itineraries/" + slug(trip, "vi")).andExpect(jsonPath("$.path.type").value("LineString"))
			.andExpect(jsonPath("$.path.coordinates[1][0]").value(105.1));
	}

	@Test
	void region_UC11_countsPublishedContentAndA1HidesRegionsWithoutIntroduction() throws Exception {
		jdbc.update("update region set content_id = null where code = 'YEN_MINH'");
		String yenMinh = regionId("YEN_MINH");
		UUID intro = published("REGION", "vi.title", "TEST Yên Minh " + tag, "regionId", yenMinh);
		String url = "/regions/" + slug(intro, "vi");
		int stays = JsonPath.<Integer>read(api(url).andReturn().getResponse().getContentAsString(), "$.stays");
		published("SERVICE", service("STAY", "TEST nhà nghỉ " + tag, "regionId", yenMinh));
		create("SERVICE", ready(service("STAY", "TEST nháp " + tag, "regionId", yenMinh)));
		published("ITINERARY", "vi.title", "TEST lịch " + tag, "itinerary.days[0].titleVi", "TEST", "itinerary.days[0].overnightRegionId", yenMinh);
		String before = api(url).andReturn().getResponse().getContentAsString();
		assertThat(JsonPath.<List<String>>read(before, "$.itineraries[*].article.title")).contains("TEST lịch " + tag);
		published("PLACE", place("Hang", "regionId", yenMinh));
		published("SERVICE", service("FOOD", "TEST quán " + tag, "regionId", yenMinh));
		published("SERVICE", service("FOOD", "TEST đã đóng " + tag, "regionId", yenMinh, "service.operatingStatus", "REPORTED_CLOSED"));
		api(url).andExpect(jsonPath("$.places").value(JsonPath.<Integer>read(before, "$.places") + 1))
			.andExpect(jsonPath("$.foodPlaces").value(JsonPath.<Integer>read(before, "$.foodPlaces") + 1));
		api(url).andExpect(jsonPath("$.stays").value(stays + 1)).andExpect(jsonPath("$.region.code").value("YEN_MINH"));
		String card = "$.items[?(@.region.code=='YEN_MINH')]";
		api("/regions").andExpect(jsonPath("$.items.length()").value(7)).andExpect(jsonPath("$.items[*].region.code")
				.value(contains("HA_GIANG_CITY", "QUAN_BA", "YEN_MINH", "LUNG_CU", "DONG_VAN", "MEO_VAC", "DU_GIA")))
			.andExpect(jsonPath(card + ".region.slug").value(slug(intro, "vi")));
		unpublish(intro);
		api(url).andExpect(status().isNotFound());
		List<Object> slugs = JsonPath.read(api("/regions").andReturn().getResponse().getContentAsString(), card + ".region.slug");
		assertThat(slugs).containsOnlyNulls();
	}

	// UC-12, UC-13, UC-14, UC-15

	@Test
	void services_UC12_areSortedByNameWithClosedOnesLast() throws Exception {
		String locality = locality(region);
		String[] here = { "localityId", locality };
		published("SERVICE", concat(service("STAY", "TEST Ấm " + tag, "service.operatingStatus", "REPORTED_CLOSED"), here));
		published("SERVICE", concat(service("STAY", "TEST Ông " + tag, "service.subtype", "HOMESTAY", "service.phone", "TEST 0123",
				"service.priceMin", "100000", "service.priceUnit", "PER_NIGHT"), here));
		published("SERVICE", concat(service("FOOD", "TEST Bếp " + tag), here));
		String filter = "/services?locality=" + one("select code from locality where id = ?::uuid", locality);
		assertThat(titles(filter, "$.items[*].name")).containsExactly("TEST Bếp " + tag, "TEST Ông " + tag, "TEST Ấm " + tag);
		assertThat(titles(filter + "&category=stay&subtype=homestay", "$.items[*].name")).containsExactly("TEST Ông " + tag);
		api(filter).andExpect(jsonPath("$.items[1].phone").value("TEST 0123")).andExpect(jsonPath("$.items[1].priceMin").value(100000))
			.andExpect(jsonPath("$.items[1].priceUnit").value("PER_NIGHT")).andExpect(jsonPath("$.items[1].checkedAt").value("2026-12-01"))
			.andExpect(jsonPath("$.items[1].operatingStatus").value("UNKNOWN")).andExpect(jsonPath("$.items[1].rentsMotorbike").isEmpty());
	}

	@Test
	void services_UC12_A1_villageWithoutServicesIsEmptyAndAnUnknownOneIsIgnored() throws Exception {
		published("SERVICE", service("FOOD", "TEST nơi khác " + tag));
		String village = one("select code from locality where id = ?::uuid", locality(region));
		assertThat(titles("/services?locality=" + village, "$.items[*].name")).isEmpty();
		assertThat(titles("/services?locality=khong-co-" + tag, "$.items[*].name")).contains("TEST nơi khác " + tag);
	}

	@Test
	void services_UC17_nameTheirSourcesAndUC13_A2_routesMayLackHours() throws Exception {
		String web = source("WEB");
		jdbc.update("update source set collected_at = '2026-11-20' where id = ?::uuid", web);
		published("SERVICE", service("TRANSPORT", "TEST xe " + tag, "service.phone", "TEST 0123", "sourceIds[1]", web,
				"service.routes[0].originVi", "TEST A " + tag, "service.routes[0].originEn", "TEST A", "service.routes[0].destinationVi", "TEST B",
				"service.routes[0].destinationEn", "TEST B", "service.routes[0].vehicleType", "TEST giường nằm",
				"service.routes[0].durationMin", "360", "service.routes[0].priceMin", "300000"));
		String route = "$.items[?(@.operator=='TEST xe " + tag + "')]";
		String body = api("/transport-routes").andReturn().getResponse().getContentAsString();
		assertThat(JsonPath.<List<String>>read(body, route + ".phone")).containsExactly("TEST 0123");
		assertThat(JsonPath.<List<Integer>>read(body, route + ".priceMin")).containsExactly(300000);
		assertThat(JsonPath.<List<Integer>>read(body, route + ".durationMin")).containsExactly(360);
		assertThat(JsonPath.<List<String>>read(body, route + ".vehicleType")).containsExactly("TEST giường nằm");
		assertThat(JsonPath.<List<Object>>read(body, route + ".departureTimes[*]")).isEmpty();
		assertThat(JsonPath.<List<String>>read(body, route + ".sources[*].title")).containsExactly(null, "TEST nguồn WEB " + tag);
		assertThat(titles("/services?category=transport", "$.items[?(@.name=='TEST xe " + tag + "')].sources[*].collectedAt"))
			.containsExactly(null, "2026-11-20");
		api("/transport-routes?origin=" + "x".repeat(5000)).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
	}

	@Test
	void transport_UC13_findsTownsWithoutAccents() throws Exception {
		published("SERVICE", service("TRANSPORT", "TEST nhà xe " + tag, "service.routes[0].originVi", "TEST Hà Nội " + tag,
				"service.routes[0].originEn", "TEST Hanoi " + tag, "service.routes[0].destinationVi", "TEST Đồng Văn",
				"service.routes[0].destinationEn", "TEST Dong Van", "service.routes[0].departureTimes", "13:30, 07:00"));
		api("/transport-routes?origin=test ha noi " + tag + "&destination=test đồng văn").andExpect(jsonPath("$.items.length()").value(1))
			.andExpect(jsonPath("$.items[0].operator").value("TEST nhà xe " + tag))
			.andExpect(jsonPath("$.items[0].departureTimes[0]").value("07:00:00"))
			.andExpect(jsonPath("$.items[0].checkedAt").value("2026-12-01"));
		api("/transport-routes?origin=test ha noi " + tag + "&destination=x").andExpect(jsonPath("$.items.length()").value(0));
	}

	@Test
	void guide_UC14_returnsOnlyMonthsWithData() throws Exception {
		UUID guide = published("GUIDE", "vi.title", "TEST mùa " + tag, "guide.topic", "SEASON", "guide.months[0].tempMin", "-1",
				"guide.months[9].highlightVi", "TEST nổi bật", "guide.months[9].crowdLevel", "HIGH");
		api("/guides/" + slug(guide, "vi")).andExpect(jsonPath("$.months.length()").value(2))
			.andExpect(jsonPath("$.months[0].tempMin").value(-1)).andExpect(jsonPath("$.months[1].month").value(10))
			.andExpect(jsonPath("$.months[1].crowdLevel").value("HIGH"));
		assertThat(titles("/guides?topic=season", "$.items[*].article.title")).contains("TEST mùa " + tag);
		assertThat(titles("/guides?topic=permit", "$.items[*].article.title")).doesNotContain("TEST mùa " + tag);
	}

	@Test
	void map_UC15_returnsWhatIsInView() throws Exception {
		published("PLACE", at(place("Trên bản đồ"), 0));
		published("SERVICE", at(service("FOOD", "TEST quán " + tag), 0));
		published("PLACE", place("Không tọa độ"));
		String box = "%s,%s,%s,%s";
		String around = box.formatted(lng - 0.00001, lat - 0.00001, lng + 0.00001, lat + 0.00001);
		api("/map/features?bbox=" + around).andExpect(jsonPath("$.type").value("FeatureCollection"))
			.andExpect(jsonPath("$.features.length()").value(2))
			.andExpect(jsonPath("$.features[0].geometry.coordinates[0]").value(lng))
			.andExpect(jsonPath("$.features[0].properties.slug").value(startsWith("test-tren-ban-do")))
			.andExpect(jsonPath("$.features[1].properties.category").value("FOOD"))
			.andExpect(jsonPath("$.features[1].properties.operatingStatus").value("UNKNOWN"))
			.andExpect(jsonPath("$.features[1].properties.checkedAt").value("2026-12-01"));
		assertThat(titles("/map/features?bbox=" + box.formatted(lng + 0.1, lat, lng + 0.2, lat), "$.features[*].properties.title"))
			.doesNotContain("TEST quán " + tag);
		for (String wrong : List.of("x", "1,2,3", "NaN,NaN,NaN,NaN", "105,23,104,22")) {
			assertThat(titles("/map/features?bbox=" + wrong, "$.features[*].properties.title")).contains("TEST quán " + tag)
				.doesNotContain("TEST Không tọa độ " + tag);
		}
	}

	// UC-30

	@Test
	void search_UC30_A1_findsEveryWordWithoutAccentsNamesFirst() throws Exception {
		UUID inSummary = published("PLACE", place("Khác", "vi.summary", "TEST gần Mã Pí Lèng " + tag));
		UUID inTitle = published("PLACE", place("Mã Pí Lèng"));
		published("SERVICE", service("STAY", "TEST Homestay " + tag));
		create("PLACE", ready(place("Mã Pí Lèng nháp")));
		api("/search?q=ma pi leng " + tag).andExpect(jsonPath("$.tooShort").value(false)).andExpect(jsonPath("$.groups.length()").value(1))
			.andExpect(jsonPath("$.groups[0].kind").value("PLACE")).andExpect(jsonPath("$.groups[0].total").value(2))
			.andExpect(jsonPath("$.groups[0].hits[0].id").value(inTitle.toString()))
			.andExpect(jsonPath("$.groups[0].hits[1].id").value(inSummary.toString()));
		// "Đồng Văn" is the region of the service, not part of its name.
		api("/search?q=homestay Đồng Văn " + tag).andExpect(jsonPath("$.groups[0].kind").value("SERVICE"))
			.andExpect(jsonPath("$.groups[0].hits[0].title").value("TEST Homestay " + tag))
			.andExpect(jsonPath("$.groups[0].hits[0].serviceCategory").value("STAY"))
			.andExpect(jsonPath("$.groups[0].hits[0].operatingStatus").value("UNKNOWN"))
			.andExpect(jsonPath("$.groups[0].hits[0].slug").isEmpty());
		api("/search?kind=service&q=" + tag).andExpect(jsonPath("$.groups.length()").value(1));
		api("/search?region=meo-vac&q=" + tag).andExpect(jsonPath("$.groups.length()").value(0));
	}

	@ParameterizedTest
	@ValueSource(strings = { "", " ", "a", " a ", "\u0000\u0000\u0000" })
	void search_UC30_A3_needsTwoCharacters(String q) throws Exception {
		mvc.perform(get("/api/v1/search").param("locale", "vi").param("q", q).with(this::fromVisitor)).andExpect(status().isOk())
			.andExpect(jsonPath("$.tooShort").value(true)).andExpect(jsonPath("$.groups.length()").value(0));
	}

	@ParameterizedTest
	@ValueSource(strings = { "<script>alert(1)</script>", "%_%", "' or 1=1 --", "a\u0000b", "\\", "\uD83D\uDE00\uD83D\uDE00", "LONG" })
	void search_UC30_A4_treatsAnythingAsPlainText(String q) throws Exception {
		mvc.perform(get("/api/v1/search").param("locale", "vi").param("q", "LONG".equals(q) ? "\uD83D\uDE00x".repeat(5000) : q + tag)
			.with(this::fromVisitor)).andExpect(status().isOk()).andExpect(jsonPath("$.groups.length()").value(0));
	}

	@Test
	void search_UC30_A5_isLimitedPerVisitor() throws Exception {
		for (int i = 0; i < 30; i++) {
			api("/search?q=" + tag).andExpect(status().isOk());
		}
		api("/search?q=" + tag).andExpect(status().isTooManyRequests()).andExpect(header().string("Retry-After", "60"))
			.andExpect(content().contentTypeCompatibleWith("application/problem+json"));
		visitor = visitor.replace("::1", "::2");
		api("/search?q=" + tag).andExpect(status().isTooManyRequests()); // same IPv6 customer
		api("/regions").andExpect(status().isOk());
		assertThat(redis.keys("public:rate:*")).isNotEmpty().noneMatch(key -> key.contains("2001"));
		visitor = "198.51.100." + ThreadLocalRandom.current().nextInt(256);
		api("/search?q=" + tag).andExpect(status().isOk());
	}

	// D-20: photos

	@Test
	void photo_D20_disappearsWithItsRightsWhileTheArticleStays() throws Exception {
		UUID photo = photo();
		mvc.perform(get("/api/v1/photos/" + photo).with(this::fromVisitor)).andExpect(status().isNotFound()); // not used yet
		UUID place = published("PLACE", place("Ảnh", "photos[0].mediaId", photo.toString(), "photos[0].altVi", "TEST mô tả"));
		assertPhoto(place, photo, true);
		mvc.perform(get("/api/v1/photos/" + photo + "/thumb").with(this::fromVisitor)).andExpect(content().contentType("image/jpeg"))
			.andExpect(header().string("Cache-Control", "max-age=600, public"));
		LocalDate today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
		rights(photo, "licenseExpiresAt", today.minusDays(1).toString());
		assertPhoto(place, photo, false);
		rights(photo, "licenseExpiresAt", today.toString());
		assertPhoto(place, photo, true);
		rights(photo, "showsPeople", "true");
		assertPhoto(place, photo, false);
		rights(photo, "showsPeople", "true", "consentRef", "TEST-1");
		assertPhoto(place, photo, true);
		assertThat(api("/places/" + slug(place, "vi")).andReturn().getResponse().getContentAsString()).doesNotContain("TEST-1");
		unpublish(place);
		mvc.perform(get("/api/v1/photos/" + photo).with(this::fromVisitor)).andExpect(status().isNotFound());
		assertThat(titles("/photo-credits", "$.items[*].id")).doesNotContain(photo.toString());
	}

	@Test
	void photoCredits_UC17_nameAuthorAndLicense() throws Exception {
		UUID photo = photo();
		published("PLACE", place("Ghi công", "photos[0].mediaId", photo.toString(), "photos[0].altVi", "TEST mô tả"));
		String credit = "$.items[?(@.id=='" + photo + "')]";
		assertThat(titles("/photo-credits", credit + ".author")).containsExactly("TEST tác giả " + tag);
		assertThat(titles("/photo-credits", credit + ".license")).containsExactly("TEST giấy phép");
	}

	private void assertPhoto(UUID place, UUID photo, boolean shown) throws Exception {
		api("/places/" + slug(place, "vi")).andExpect(status().isOk()).andExpect(jsonPath("$.article.photos.length()").value(shown ? 1 : 0));
		assertThat(titles("/photo-credits", "$.items[*].id").contains(photo.toString())).isEqualTo(shown);
		mvc.perform(get("/api/v1/photos/" + photo).with(this::fromVisitor)).andExpect(status().is(shown ? 200 : 404));
	}

	// UC-40

	@Test
	void change_UC40_reachesEveryPageThatShowsIt() throws Exception {
		String locality = locality(region);
		UUID place = published("PLACE", place("Đầu", "vi.slug", "test-uc40-" + tag, "localityId", locality));
		UUID trip = published("ITINERARY", "vi.title", "TEST lịch " + tag, "itinerary.days[0].stops[0].placeId", place.toString());
		String tripUrl = "/itineraries/" + slug(trip, "vi");
		String placeUrl = "/places/test-uc40-" + tag;
		assertThat(allPlaces("")).contains("TEST Đầu " + tag);
		api(tripUrl).andExpect(jsonPath("$.schedule[0].stops[0].place.title").value("TEST Đầu " + tag));
		assertThat(titles("/sitemap-entries", "$.items[*].slugs.vi")).contains("test-uc40-" + tag);

		String[] edit = ready(place("Sau", "vi.slug", "test-uc40-" + tag, "localityId", locality));
		save(place, 0, edit);
		submit(place, 1);
		api(placeUrl).andExpect(jsonPath("$.article.title").value("TEST Đầu " + tag)); // waits for approval
		publish(place, 1);
		api(placeUrl).andExpect(jsonPath("$.article.title").value("TEST Sau " + tag));
		api(tripUrl).andExpect(jsonPath("$.schedule[0].stops[0].place.title").value("TEST Sau " + tag));

		send("/cms/regions/localities/" + locality, "nameVi", "TEST Làng mới " + tag, "nameEn", "TEST New " + tag);
		api(placeUrl).andExpect(jsonPath("$.locality.name").value("TEST Làng mới " + tag));

		send("/cms/sources/" + source, "type", "OFFICIAL", "title", "TEST nguồn mới " + tag);
		api(placeUrl).andExpect(jsonPath("$.article.sources[0].title").value("TEST nguồn mới " + tag));

		unpublish(place);
		assertThat(allPlaces("")).doesNotContain("TEST Sau " + tag);
		api(tripUrl).andExpect(jsonPath("$.schedule[0].stops[0].place").isEmpty());
		assertThat(titles("/sitemap-entries", "$.items[*].slugs.vi")).doesNotContain("test-uc40-" + tag);
	}

	@Test
	void cache_UC40_A2_isUsedUntilAChangeIsReallySaved() throws Exception {
		UUID place = published("PLACE", place("Giữ"));
		String url = "/places/" + slug(place, "vi");
		api(url);
		jdbc.update("update translation set title = 'TEST chưa báo' where content_id = ?", place);
		transaction.executeWithoutResult(tx -> {
			events.publishEvent(new PublicDataChanged());
			tx.setRollbackOnly();
		});
		api(url).andExpect(jsonPath("$.article.title").value("TEST Giữ " + tag));
		transaction.executeWithoutResult(tx -> events.publishEvent(new PublicDataChanged()));
		api(url).andExpect(jsonPath("$.article.title").value("TEST chưa báo"));
		assertThat(redis.keys("public:*:PLACE:" + slug(place, "vi") + ":vi")).isNotEmpty()
			.allMatch(key -> redis.getExpire(key) > 0 && redis.getExpire(key) <= 600);
	}

	@Test
	void sitemap_UC19_leavesOutServices() throws Exception {
		UUID service = published("SERVICE", service("FOOD", "TEST quán " + tag));
		assertThat(titles("/sitemap-entries", "$.items[*].slugs.vi")).doesNotContain(slug(service, "vi"));
		assertThat(titles("/sitemap-entries", "$.items[*].kind")).doesNotContain("SERVICE");
	}

	// Access

	@Test
	void api_isReadOnlyAndNeedsAKnownLanguage() throws Exception {
		mvc.perform(get("/api/v1/places").with(this::fromVisitor)).andExpect(status().isBadRequest())
			.andExpect(content().contentType("application/problem+json"));
		api("/places", "fr").andExpect(status().isBadRequest());
		mvc.perform(head("/api/v1/places").param("locale", "vi").with(this::fromVisitor)).andExpect(status().isOk());
		mvc.perform(head("/api/v1/anything").with(this::fromVisitor)).andExpect(status().isUnauthorized());
		mvc.perform(post("/api/v1/places").param("locale", "vi").with(this::fromVisitor)).andExpect(status().isForbidden());
		mvc.perform(post("/api/v1/places").param("locale", "vi").with(csrf()).with(this::fromVisitor)).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/v1/photos/khong-phai-uuid").with(this::fromVisitor)).andExpect(status().isBadRequest());
	}

	// Helpers

	private MockHttpServletRequest fromVisitor(MockHttpServletRequest request) {
		request.setRemoteAddr(visitor);
		return request;
	}

	private ResultActions api(String url) throws Exception {
		return api(url, "vi");
	}

	private ResultActions api(String url, String locale) throws Exception {
		return mvc.perform(get("/api/v1" + url).param("locale", locale).with(this::fromVisitor));
	}

	private List<String> titles(String url, String path) throws Exception {
		return JsonPath.read(api(url).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), path);
	}

	private List<String> allPlaces(String filters) throws Exception {
		List<String> titles = new ArrayList<>();
		int pages = 1;
		for (int page = 1; page <= pages; page++) {
			String body = api("/places?page=" + page + filters).andReturn().getResponse().getContentAsString();
			pages = JsonPath.read(body, "$.pages");
			titles.addAll(JsonPath.<List<String>>read(body, "$.items[*].article.title"));
		}
		return titles;
	}

	private String slug(UUID id, String locale) {
		return one("select slug from translation where content_id = ? and locale = ?", id, locale);
	}

	private String[] ready(String... fields) {
		return concat(new String[] { "vi.ready", "true", "checkedAt", "2026-12-01", "sourceIds[0]", source }, fields);
	}

	private String[] at(String[] fields, double north) {
		return concat(fields, new String[] { "lat", String.format(Locale.ROOT, "%.6f", lat + north), "lng", String.valueOf(lng) });
	}

	private String[] service(String category, String name, String... extra) {
		return concat(new String[] { "vi.title", name, "regionId", region, "service.category", category, "service.name", name }, extra);
	}

	private UUID published(String kind, String... fields) throws Exception {
		UUID id = create(kind, ready(fields));
		submit(id, 0);
		publish(id, 0);
		return id;
	}

	private void publish(UUID id, int version) throws Exception {
		as(publisher, () -> send("/cms/reviews/" + id + "/publish", "version", String.valueOf(version)));
		assertThat(state(id)).isEqualTo("PUBLISHED");
	}

	private void unpublish(UUID id) throws Exception {
		as(publisher, () -> send("/cms/reviews/" + id + "/unpublish", "reason", "TEST"));
		assertThat(state(id)).isEqualTo("ARCHIVED");
	}

	private UUID photo() throws Exception {
		BufferedImage image = new BufferedImage(60, 40, BufferedImage.TYPE_INT_RGB);
		for (int x = 0; x < 60; x++) {
			image.setRGB(x, 20, ThreadLocalRandom.current().nextInt(0x1000000));
		}
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(image, "png", out);
		return idFrom(mvc.perform(multipart("/cms/media").file(new MockMultipartFile("file", "TEST.png", "image/png", out.toByteArray()))
			.param("author", "TEST tác giả " + tag).param("license", "TEST giấy phép").param("showsPeople", "false").cookie(editor)
			.with(csrf())).andReturn());
	}

	private void rights(UUID photo, String... fields) throws Exception {
		send("/cms/media/" + photo, concat(new String[] { "version", one("select version from media_asset where id = ?", photo), "author",
				"TEST tác giả " + tag, "license", "TEST giấy phép", "showsPeople", "false" }, fields)).andExpect(status().is3xxRedirection());
	}

}
