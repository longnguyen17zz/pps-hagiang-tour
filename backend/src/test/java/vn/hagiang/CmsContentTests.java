package vn.hagiang;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** HG-05b: UC-03, UC-22, UC-23, UC-25, UC-26, UC-29. All content here is test-only. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class CmsContentTests {

	static final String PASSWORD = "TEST-mật-khẩu-1";

	static final String NO_ROWS = "Không có nội dung nào khớp bộ lọc.";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	PasswordEncoder encoder;

	/** Makes titles, and so slugs, unique per test. */
	String tag;

	UUID editorId;

	Cookie editor;

	String region;

	@BeforeEach
	void signInAsEditor() throws Exception {
		tag = "t" + UUID.randomUUID().toString().substring(0, 8);
		editorId = user("EDITOR");
		editor = signIn(editorId);
		region = regionId("DONG_VAN");
	}

	// UC-03: every kind

	@Test
	void create_UC03_storesAPlaceWithEverythingTyped() throws Exception {
		String source = source("FIELD");
		UUID id = create("PLACE", place("Đèo", "lat", "23.25", "lng", "105.4", "place.addressCurrent", "TEST địa chỉ",
				"place.visitMinutesMin", "15", "place.visitMinutesMax", "30", "en.title", "TEST Pass " + tag, "en.ready", "true",
				"checkedAt", "2026-12-01", "sourceIds[0]", source, "sections[0].key", "TIP", "sections[0].bodyVi", "TEST mẹo 1",
				"sections[1].key", "TIP", "sections[1].bodyVi", "TEST mẹo 2", "sections[1].bodyEn", "TEST tip 2",
				"faqs[0].questionVi", "TEST hỏi", "faqs[0].answerVi", "TEST đáp"));

		assertThat(one("select concat_ws('|', c.status, c.version, c.checked_at, p.category, p.address_current, p.visit_minutes_min, "
				+ "p.visit_minutes_max, ST_Y(p.location::geometry), ST_X(p.location::geometry)) from content_item c "
				+ "join place p on p.content_id = c.id where c.id = ?", id))
			.isEqualTo("DRAFT|0|2026-12-01|PASS|TEST địa chỉ|15|30|23.25|105.4");
		assertThat(all("select locale || ' ' || slug || ' ' || is_ready from translation where content_id = ? order by locale", id))
			.containsExactly("en test-pass-" + tag + " true", "vi test-deo-" + tag + " false");
		assertThat(all("select locale || ' ' || position || ' ' || body from content_section where content_id = ? order by position, locale", id))
			.containsExactly("vi 1 TEST mẹo 1", "en 2 TEST tip 2", "vi 2 TEST mẹo 2");
		assertThat(all("select question || answer from faq_item where content_id = ?", id)).containsExactly("TEST hỏiTEST đáp");
		assertThat(all("select source_id::text from content_source where content_id = ?", id)).containsExactly(source);
		assertThat(actions(id)).containsExactly("CONTENT_CREATED");
		open("/cms/content/" + id).andExpect(status().isOk())
			.andExpect(content().string(allOf(containsString("TEST mẹo 2"), containsString("value=\"23.25\""),
					containsString("value=\"2026-12-01\""))));
	}

	@Test
	void create_UC03_storesAServiceWithRoutes() throws Exception {
		UUID id = create("SERVICE", "vi.title", "TEST xe " + tag, "regionId", region, "service.category", "TRANSPORT", "service.name",
				"TEST nhà xe", "service.rentsMotorbike", "false", "service.priceMin", "100000", "service.priceUnit", "PER_PERSON",
				"service.routes[0].originVi", "TEST A", "service.routes[0].originEn", "TEST A", "service.routes[0].destinationVi",
				"TEST B", "service.routes[0].destinationEn", "TEST B", "service.routes[0].departureTimes", "13:30, 07:00");
		assertThat(one("select concat_ws('|', category, price_min, price_unit, rents_motorbike, operating_status) from service_listing "
				+ "where content_id = ?", id)).isEqualTo("TRANSPORT|100000|PER_PERSON|f|UNKNOWN");
		assertThat(one("select departure_times::text from transport_route where service_id = ?", id)).isEqualTo("{07:00:00,13:30:00}");
		open("/cms/content/" + id).andExpect(status().isOk()).andExpect(content().string(containsString("13:30, 07:00")));
		open("/cms/content/" + id + "/preview").andExpect(status().isOk())
			.andExpect(content().string(allOf(containsString("TEST A – TEST B"), containsString("Chưa xác nhận"))));
	}

	@Test
	void create_UC03_storesAGuideWithMonths() throws Exception {
		UUID id = create("GUIDE", "vi.title", "TEST mùa " + tag, "guide.topic", "SEASON", "guide.months[0].tempMin", "-1",
				"guide.months[0].tempMax", "12", "guide.months[9].highlightVi", "TEST nổi bật", "guide.months[9].crowdLevel", "HIGH");
		assertThat(all("select concat_ws('|', month, temp_min, temp_max, highlight_vi, crowd_level) from month_note "
				+ "where content_id = ? order by month", id)).containsExactly("1|-1|12", "10|TEST nổi bật|HIGH");
		open("/cms/content/" + id).andExpect(status().isOk());
		open("/cms/content/" + id + "/preview").andExpect(status().isOk())
			.andExpect(content().string(containsString("Chưa có dữ liệu")));
	}

	@Test
	void create_UC03_allowsOneIntroductionPerRegion() throws Exception {
		jdbc.update("update region set content_id = null where code = 'DU_GIA'");
		String duGia = regionId("DU_GIA");
		UUID id = create("REGION", "vi.title", "TEST khu vực " + tag, "regionId", duGia);
		assertThat(one("select content_id::text from region where code = 'DU_GIA'")).isEqualTo(id.toString());
		send("/cms/content?kind=REGION", "vi.title", "TEST khu vực khác " + tag, "regionId", duGia)
			.andExpect(content().string(containsString("Khu vực này đã có bài giới thiệu khác.")));
		save(id, 0, "vi.title", "TEST khu vực " + tag, "regionId", duGia).andExpect(status().is3xxRedirection());
		open("/cms/regions").andExpect(content().string(containsString("TEST khu vực " + tag)));
		remove(id);
		assertThat(one("select content_id::text from region where code = 'DU_GIA'")).isNull();
	}

	@ParameterizedTest
	@ValueSource(strings = { "REGION", "PLACE", "SERVICE", "ITINERARY", "GUIDE" })
	void newForm_UC03_rendersAndRefusesAnEmptyDraft(String kind) throws Exception {
		open("/cms/content/new?kind=" + kind).andExpect(status().isOk());
		send("/cms/content?kind=" + kind).andExpect(status().isOk())
			.andExpect(content().string(containsString("Nhập tiêu đề ít nhất một ngôn ngữ.")));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = { "lat|23.2|vùng Hà Giang", "lat|abc|không hợp lệ", "place.category|NOPE|không hợp lệ",
			"place.visitMinutesMin|0|Thời gian tham quan", "vi.slug|Có Dấu|Đường dẫn", "sections[0].bodyVi|TEST|Chọn loại",
			"faqs[0].questionVi|TEST|câu trả lời", "en.body|TEST|thiếu tiêu đề", "checkedAt|32/13/2026|không hợp lệ" })
	void create_UC03_refusesInvalidInputAndKeepsWhatWasTyped(String field, String value, String message) throws Exception {
		send("/cms/content?kind=PLACE", place("Giữ lại", field, value)).andExpect(status().isOk())
			.andExpect(content().string(allOf(containsString(message), containsString("TEST Giữ lại " + tag))));
		assertThat(count("select count(*) from translation where title like ?", "%" + tag)).isZero();
	}

	@Test
	void create_UC03_refusesAVillageOfAnotherRegion() throws Exception {
		String locality = locality(regionId("YEN_MINH"));
		send("/cms/content?kind=PLACE", place("Làng", "localityId", locality))
			.andExpect(content().string(containsString("Làng đã chọn không thuộc khu vực đã chọn.")));
		assertThat(count("select count(*) from content_item where created_by = ?", editorId)).isZero();
	}

	@Test
	void create_UC03_ignoresFieldsAnEditorMayNotSet() throws Exception {
		UUID id = create("PLACE", place("Quyền", "status", "PUBLISHED", "publishedAt", "2026-01-01", "reviewedBy", editorId.toString()));
		assertThat(one("select concat_ws('|', status, published_at, reviewed_by) from content_item where id = ?", id)).isEqualTo("DRAFT");
	}

	// UC-03: exceptions

	@Test
	void save_UC03_A1_reportsAConflictAndKeepsWhatWasTyped() throws Exception {
		UUID id = create("PLACE", place("Gốc"));
		save(id, 0, place("Người đầu")).andExpect(redirectedUrl("/cms/content/" + id));
		save(id, 0, place("Người sau")).andExpect(status().isOk())
			.andExpect(content().string(allOf(containsString("đã lưu bài này lúc"), containsString("TEST Người sau " + tag))));
		assertThat(title(id)).isEqualTo("TEST Người đầu " + tag);
	}

	@Test
	void save_UC03_A2_A8_keepsThePublicVersionUntilApproval() throws Exception {
		UUID id = create("PLACE", place("Công khai"));
		publish(id);
		save(id, 0, place("Bản sửa")).andExpect(status().is3xxRedirection());
		assertThat(title(id)).isEqualTo("TEST Công khai " + tag);
		assertThat(state(id)).isEqualTo("PUBLISHED");
		open("/cms/content/" + id)
			.andExpect(content().string(allOf(containsString("TEST Bản sửa " + tag), containsString("chưa hiện ra công khai"))));

		submit(id, 1);
		assertThat(state(id)).isEqualTo("PUBLISHED");
		save(id, 1, place("Lần nữa")).andExpect(content().string(containsString("Bài đang chờ duyệt")));
		withdraw(id);
		assertThat(state(id)).isEqualTo("PUBLISHED");
		save(id, 1, place("Lần nữa")).andExpect(status().is3xxRedirection());
	}

	@Test
	void submit_UC03_refusesAPublishedItemWithoutChanges() throws Exception {
		UUID id = create("PLACE", place("Không đổi"));
		publish(id);
		submit(id, 0);
		open("/cms/content/" + id).andExpect(status().isOk());
		assertThat(count("select count(*) from approval_flow where content_id = ?", id)).isZero();
	}

	@Test
	void submit_UC03_A3_A6_A7_listsWhatIsMissingLocksAndCanBeWithdrawn() throws Exception {
		UUID id = create("PLACE", place("Duyệt"));
		open("/cms/content/" + id + "/submit").andExpect(status().isOk())
			.andExpect(content().string(allOf(containsString("Thiếu nguồn."), containsString("Thiếu ngày kiểm tra"),
					containsString("Chưa ngôn ngữ nào"))));
		submit(id, 0);
		assertThat(state(id)).isEqualTo("IN_REVIEW");
		assertThat(one("select status from approval_flow where content_id = ?", id)).isEqualTo("PENDING");
		save(id, 0, place("Khi chờ")).andExpect(content().string(containsString("hãy rút lại trước khi sửa")));
		open("/cms/content/" + id).andExpect(content().string(containsString("disabled")));

		withdraw(id);
		assertThat(state(id)).isEqualTo("DRAFT");
		assertThat(one("select status from approval_flow where content_id = ?", id)).isEqualTo("CANCELLED");
		assertThat(actions(id)).containsExactly("CONTENT_CREATED", "CONTENT_SUBMITTED", "CONTENT_WITHDRAWN");
	}

	@Test
	void submit_UC03_refusesAVersionThePersonHasNotSeen() throws Exception {
		UUID id = create("PLACE", place("Cũ"));
		save(id, 0, place("Mới"));
		submit(id, 0);
		assertThat(state(id)).isEqualTo("DRAFT");
	}

	@Test
	void submit_UC03_permitGuideNeedsAnOfficialSource() throws Exception {
		UUID id = create("GUIDE", "vi.title", "TEST giấy phép " + tag, "guide.topic", "PERMIT", "vi.ready", "true", "checkedAt",
				"2026-12-01", "sourceIds[0]", source("WEB"));
		open("/cms/content/" + id + "/submit").andExpect(content().string(containsString("cần ít nhất một nguồn chính thức")));
		save(id, 0, "vi.title", "TEST giấy phép " + tag, "guide.topic", "PERMIT", "vi.ready", "true", "checkedAt", "2026-12-01",
				"sourceIds[0]", source("OFFICIAL"));
		open("/cms/content/" + id + "/submit").andExpect(content().string(containsString("Bài đã đủ các mục bắt buộc.")));
	}

	@Test
	void save_UC03_A4_refusesAnAddressInUse() throws Exception {
		UUID first = create("PLACE", place("Trùng"));
		send("/cms/content?kind=PLACE", place("Trùng")).andExpect(status().isOk())
			.andExpect(content().string(containsString("đã được bài")));
		create("GUIDE", "vi.title", "TEST Trùng " + tag, "guide.topic", "OTHER");

		// Also an address that so far exists only in unpublished edits.
		publish(first);
		save(first, 0, place("Đổi tên"));
		send("/cms/content?kind=PLACE", place("Đổi tên")).andExpect(content().string(containsString("đã được bài")));
	}

	@Test
	void preview_UC03_A5_dropsHtmlScriptsAndImages() throws Exception {
		UUID id = create("PLACE", place("Lọc", "vi.body", "**đậm** <script>alert(1)</script> <img src=x onerror=alert(2)>\n\n"
				+ "<div onclick=\"x()\">khối</div>\n\n[xấu](javascript:alert(3)) ![ảnh](https://example.test/a.png)",
				"vi.summary", "<b>tóm tắt</b>"));
		String page = open("/cms/content/" + id + "/preview").andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		assertThat(page).contains("<strong>đậm</strong>", "&lt;b&gt;tóm tắt&lt;/b&gt;")
			.doesNotContain("<script>alert", "onerror", "onclick", "javascript:", "example.test/a.png");
		open("/cms/content/" + id + "/preview?locale=en")
			.andExpect(content().string(containsString("Chưa có nội dung cho ngôn ngữ này.")));
	}

	@Test
	void preview_UC25_doesNotShowWhoCollectedTheSource() throws Exception {
		UUID id = create("PLACE", place("Nguồn", "sourceIds[0]", source("INTERVIEW")));
		open("/cms/content/" + id + "/preview").andExpect(content()
			.string(allOf(containsString("TEST nguồn INTERVIEW"), not(containsString("TEST người thu thập")))));
	}

	@Test
	void session_UC20_A4_answersOnlyWhileSignedIn() throws Exception {
		open("/cms/session").andExpect(status().isOk()).andExpect(jsonPath("$.csrf").isNotEmpty());
		mvc.perform(get("/cms/session")).andExpect(redirectedUrl("/cms/login"));
	}

	// UC-22

	@Test
	void search_UC22_A1_findsVietnameseWithoutAccents() throws Exception {
		create("PLACE", place("Đèo Mã Pí Lèng"));
		for (String q : new String[] { "deo ma pi leng " + tag, "ĐÈO MÃ PÍ LÈNG " + tag }) {
			search("q", q).andExpect(content().string(containsString("TEST Đèo Mã Pí Lèng " + tag)));
		}
		search("q", "%").andExpect(content().string(not(containsString(tag))));
	}

	@Test
	void search_UC22_filters() throws Exception {
		create("PLACE", place("Một thứ tiếng"));
		String row = "TEST Một thứ tiếng " + tag;
		search("q", tag, "kind", "PLACE", "status", "DRAFT", "region", region, "mine", "true", "untranslated", "true")
			.andExpect(content().string(containsString(row)));
		for (String[] other : new String[][] { { "kind", "GUIDE" }, { "status", "PUBLISHED" }, { "region", regionId("YEN_MINH") } }) {
			search("q", tag, other[0], other[1]).andExpect(content().string(containsString(NO_ROWS)));
		}
		Cookie colleague = signIn(user("PUBLISHER"));
		mvc.perform(get("/cms/content").cookie(colleague).param("q", tag).param("mine", "true"))
			.andExpect(content().string(containsString(NO_ROWS)));
		mvc.perform(get("/cms/content").cookie(colleague).param("q", tag)).andExpect(content().string(containsString(row)));
	}

	@ParameterizedTest
	@CsvSource({ "kind,NOPE", "region,abc", "page,-1", "page,999999999", "q,'", "kind,''" })
	void search_UC22_survivesOddFilters(String name, String value) throws Exception {
		search(name, value).andExpect(status().isOk());
	}

	// UC-23

	@Test
	void itinerary_UC23_storesDaysAndStopsInOrder() throws Exception {
		UUID stop = create("PLACE", place("Điểm"));
		MvcResult saved = send("/cms/content?kind=ITINERARY", "vi.title", "TEST lịch " + tag, "itinerary.difficulty", "TEST",
				"itinerary.distanceKm", "100", "itinerary.days[0].titleVi", "TEST ngày 1", "itinerary.days[0].distanceKm", "40.5",
				"itinerary.days[0].overnightRegionId", region, "itinerary.days[0].stops[0].placeId", stop.toString(),
				"itinerary.days[0].stops[0].suggestedTime", "08:30", "itinerary.days[0].stops[1].noteVi", "TEST ăn trưa",
				"itinerary.days[1].titleVi", "TEST ngày 2", "itinerary.days[1].distanceKm", "50",
				"itinerary.days[1].meals", "LUNCH", "itinerary.path", "TEST forged").andReturn();
		UUID id = idFrom(saved);
		assertThat(all("select concat_ws('|', d.day_no, d.title_vi, d.distance_km, d.meals::text, s.position, s.place_id, "
				+ "s.suggested_time, s.note_vi) from itinerary_day d left join itinerary_stop s on s.day_id = d.id "
				+ "where d.itinerary_id = ? order by d.day_no, s.position", id))
			.containsExactly("1|TEST ngày 1|40.5|{}|1|" + stop + "|08:30:00", "1|TEST ngày 1|40.5|{}|2|TEST ăn trưa",
					"2|TEST ngày 2|50.0|{LUNCH}");
		// A2 and A3: saved, with warnings.
		assertThat(saved.getFlashMap().get("warnings").toString()).contains("chưa publish", "TEST Điểm " + tag, "90.5", "100.0");
		open("/cms/content/" + id).andExpect(status().isOk()).andExpect(content().string(allOf(containsString("08:30"),
				containsString("name=\"itinerary.days[0].stops[1].noteVi\""), containsString("Chưa có. Trang công khai"))));
		open("/cms/content/" + id + "/preview").andExpect(status().isOk()).andExpect(content().string(containsString("TEST ăn trưa")));
	}

	@Test
	void route_UC23_A4_refusesBadFilesAndKeepsTheOldRoute() throws Exception {
		UUID id = create("ITINERARY", "vi.title", "TEST tuyến " + tag, "itinerary.days[0].titleVi", "TEST");
		upload(id, 0, "{\"type\":\"Feature\",\"geometry\":{\"type\":\"LineString\",\"coordinates\":[[105.0,22.8,900],[105.1,23.0]]}}");
		String path = "select ST_AsText(path::geometry) from itinerary where content_id = ?";
		assertThat(one(path, id)).isEqualTo("LINESTRING(105 22.8,105.1 23)");
		for (String bad : List.of("not json", "", "[]", "{\"type\":\"Point\",\"coordinates\":[105,23]}",
				"{\"type\":\"LineString\",\"coordinates\":[[105,23]]}", "{\"type\":\"LineString\",\"coordinates\":[[23,105],[23.1,105]]}")) {
			assertThat(upload(id, 1, bad).getFlashMap().keySet()).as(bad).contains("error");
		}
		assertThat(one(path, id)).isEqualTo("LINESTRING(105 22.8,105.1 23)");

		// Saving the form keeps the route; removing it is a separate action.
		save(id, 1, "vi.title", "TEST tuyến " + tag, "itinerary.days[0].titleVi", "TEST 2").andExpect(status().is3xxRedirection());
		assertThat(one(path, id)).isNotNull();
		send("/cms/content/" + id + "/route/remove", "version", "2");
		assertThat(one(path, id)).isNull();
	}

	// UC-25

	@Test
	void source_UC25_isSharedAndCannotBeDeletedWhileUsed() throws Exception {
		String source = source("FIELD");
		UUID id = create("PLACE", place("Dùng nguồn", "sourceIds[0]", source));
		open("/cms/sources/" + source).andExpect(status().isOk())
			.andExpect(content().string(containsString("TEST Dùng nguồn " + tag)));
		MvcResult refused = send("/cms/sources/" + source + "/remove").andReturn();
		assertThat(refused.getFlashMap().get("error").toString()).contains("TEST Dùng nguồn " + tag);

		save(id, 0, place("Dùng nguồn"));
		send("/cms/sources/" + source + "/remove").andExpect(redirectedUrl("/cms/sources"));
		assertThat(actions(UUID.fromString(source))).containsExactly("SOURCE_CREATED", "SOURCE_DELETED");
		assertThat(all("select coalesce(before::text, '') || coalesce(after::text, '') from audit_log where entity_id = ?",
				UUID.fromString(source))).noneMatch(entry -> entry.contains("người thu thập"));
	}

	@Test
	void source_UC25_A2_countsUnpublishedEdits() throws Exception {
		String source = source("FIELD");
		UUID id = create("PLACE", place("Sửa nguồn"));
		publish(id);
		save(id, 0, place("Sửa nguồn", "sourceIds[0]", source));
		assertThat(send("/cms/sources/" + source + "/remove").andReturn().getFlashMap().keySet()).contains("error");
	}

	@Test
	void source_UC25_A1_refusesInvalidInput() throws Exception {
		send("/cms/sources", "type", "WEB", "title", "TEST " + tag).andExpect(content().string(containsString("cần có link")));
		send("/cms/sources", "type", "WEB", "title", "TEST " + tag, "url", "javascript:alert(1)")
			.andExpect(content().string(containsString("Link phải bắt đầu")));
		send("/cms/sources", "type", "WEB", "title", "").andExpect(content().string(containsString("Nhập tên nguồn.")));
		send("/cms/sources", "type", "NOPE", "title", "TEST " + tag).andExpect(status().isOk())
			.andExpect(content().string(containsString("không hợp lệ")));
		assertThat(count("select count(*) from source where title like ?", "%" + tag)).isZero();
		open("/cms/sources/new").andExpect(status().isOk());
	}

	@Test
	void source_UC25_canBeChangedAndFound() throws Exception {
		String source = source("FIELD");
		send("/cms/sources/" + source, "type", "WEB", "title", "TEST đổi " + tag, "url", "https://example.test/" + tag)
			.andExpect(redirectedUrl("/cms/sources/" + source));
		mvc.perform(get("/cms/sources").cookie(editor).param("q", "doi " + tag))
			.andExpect(content().string(containsString("https://example.test/" + tag)));
	}

	// UC-26

	@Test
	void locality_UC26_isAddedChangedAndDeleted() throws Exception {
		String id = locality(region);
		open("/cms/regions/" + region).andExpect(status().isOk()).andExpect(content().string(containsString("TEST Làng " + tag)));
		assertThat(send("/cms/regions/" + region + "/localities", "nameVi", "TEST làng " + tag, "nameEn", "TEST").andReturn()
			.getFlashMap().get("error").toString()).contains("Đã có làng cùng tên");
		send("/cms/regions/localities/" + id, "nameVi", "TEST Làng " + tag, "nameEn", "TEST", "lat", "23.2", "lng", "105.3", "loopKm", "90");
		assertThat(one("select loop_km || ' ' || ST_Y(location::geometry) from locality where id = ?", UUID.fromString(id)))
			.isEqualTo("90 23.2");
		open("/cms/regions/localities/" + id).andExpect(status().isOk());

		UUID place = create("PLACE", place("Trong làng", "localityId", id));
		assertThat(send("/cms/regions/localities/" + id + "/remove").andReturn().getFlashMap().get("error").toString())
			.contains("TEST Trong làng " + tag);
		remove(place);
		send("/cms/regions/localities/" + id + "/remove").andExpect(redirectedUrl("/cms/regions/" + region));
		assertThat(actions(UUID.fromString(id))).containsExactly("LOCALITY_CREATED", "LOCALITY_CHANGED", "LOCALITY_DELETED");
	}

	@ParameterizedTest
	@CsvSource({ "TEST,'',,", "'',TEST,,", "TEST,TEST,10.5,106.7", "TEST,TEST,23.2,", "TEST,TEST,abc,105" })
	void locality_UC26_refusesInvalidInput(String vi, String en, String lat, String lng) throws Exception {
		assertThat(send("/cms/regions/" + region + "/localities", "nameVi", vi, "nameEn", en, "lat", lat == null ? "" : lat, "lng",
				lng == null ? "" : lng).andReturn().getFlashMap().keySet()).contains("error");
	}

	@Test
	void region_UC26_movesButCannotBeAddedOrDeleted() throws Exception {
		send("/cms/regions/" + region, "lat", "23.27", "lng", "105.36").andExpect(redirectedUrl("/cms/regions/" + region));
		assertThat(one("select ST_Y(location::geometry)::text from region where code = 'DONG_VAN'")).isEqualTo("23.27");
		assertThat(send("/cms/regions/" + region, "lat", "abc", "lng", "105").andReturn().getResponse().getStatus()).isEqualTo(400);
		send("/cms/regions", "nameVi", "TEST").andExpect(status().isMethodNotAllowed());
		send("/cms/regions/" + region + "/remove").andExpect(status().isNotFound());
	}

	// UC-29

	@Test
	void remove_UC29_deletesADraftThatWasNeverPublic() throws Exception {
		UUID id = create("PLACE", place("Xóa"));
		save(id, 0, place("Xóa"));
		submit(id, 1);
		assertThat(remove(id).getFlashMap().keySet()).as("A3").contains("error");
		withdraw(id);
		assertThat(remove(id).getResponse().getRedirectedUrl()).isEqualTo("/cms/content");
		assertThat(count("select count(*) from content_item where id = ?", id)).isZero();
		assertThat(one("select before -> 'draft' -> 'vi' ->> 'title' from audit_log where entity_id = ? and action = 'CONTENT_DELETED'", id))
			.isEqualTo("TEST Xóa " + tag);
		open("/cms/content/" + id).andExpect(status().isNotFound());
	}

	@Test
	void remove_UC29_A2_archivesWhatWasPublic() throws Exception {
		UUID id = create("PLACE", place("Từng publish"));
		publish(id);
		assertThat(remove(id).getFlashMap().get("error").toString()).contains("unpublish");
		jdbc.update("update content_item set status = 'DRAFT' where id = ?", id);
		remove(id);
		assertThat(state(id)).isEqualTo("ARCHIVED");
		save(id, 0, place("Từng publish")).andExpect(content().string(containsString("cần khôi phục trước khi sửa")));
		search("q", tag, "status", "ARCHIVED").andExpect(content().string(containsString("TEST Từng publish " + tag)));
	}

	@Test
	void remove_UC29_A1_refusesAPlaceUsedInAnItinerary() throws Exception {
		UUID place = create("PLACE", place("Điểm dừng"));
		create("ITINERARY", "vi.title", "TEST lịch " + tag, "itinerary.days[0].stops[0].placeId", place.toString());
		assertThat(remove(place).getFlashMap().get("error").toString()).contains("TEST lịch " + tag);
	}

	@Test
	void remove_UC29_A4_editorsDeleteOnlyTheirOwnDrafts() throws Exception {
		UUID id = create("PLACE", place("Của tôi"));
		Cookie mine = editor;
		editor = signIn(user("EDITOR"));
		assertThat(remove(id).getFlashMap().keySet()).contains("error");
		editor = signIn(user("PUBLISHER"));
		assertThat(remove(id).getFlashMap().keySet()).contains("notice");
		editor = mine;
	}

	// Roles

	@ParameterizedTest
	@ValueSource(strings = { "/cms/content", "/cms/content/new?kind=PLACE", "/cms/sources", "/cms/regions" })
	void contentPagesAreClosedToAdminOnlyAccountsAndStrangers(String path) throws Exception {
		mvc.perform(get(path).cookie(signIn(user("ADMIN")))).andExpect(status().isForbidden());
		mvc.perform(get(path)).andExpect(redirectedUrl("/cms/login"));
		open(path).andExpect(status().isOk());
	}

	@Test
	void unknownIdsAreNotFound() throws Exception {
		for (String path : new String[] { "/cms/content/", "/cms/sources/", "/cms/regions/", "/cms/regions/localities/" }) {
			open(path + UUID.randomUUID()).andExpect(status().isNotFound());
		}
		save(UUID.randomUUID(), 0, place("Không có")).andExpect(status().isNotFound());
	}

	// Helpers

	/** Smallest valid place, plus or overridden by extra fields. */
	private String[] place(String name, String... extra) {
		return concat(new String[] { "vi.title", "TEST " + name + " " + tag, "regionId", region, "place.category", "PASS" }, extra);
	}

	private UUID create(String kind, String... fields) throws Exception {
		return idFrom(send("/cms/content?kind=" + kind, fields).andReturn());
	}

	private static UUID idFrom(MvcResult result) throws Exception {
		String url = result.getResponse().getRedirectedUrl();
		assertThat(url).as(result.getResponse().getContentAsString()).isNotNull();
		return UUID.fromString(url.substring(url.lastIndexOf('/') + 1));
	}

	private ResultActions save(UUID id, int version, String... fields) throws Exception {
		return send("/cms/content/" + id, concat(new String[] { "version", String.valueOf(version) }, fields));
	}

	private void submit(UUID id, int version) throws Exception {
		send("/cms/content/" + id + "/submit", "version", String.valueOf(version)).andExpect(status().is3xxRedirection());
	}

	private void withdraw(UUID id) throws Exception {
		send("/cms/content/" + id + "/withdraw").andExpect(status().is3xxRedirection());
	}

	private MvcResult remove(UUID id) throws Exception {
		return send("/cms/content/" + id + "/remove").andReturn();
	}

	private MvcResult upload(UUID id, int version, String file) throws Exception {
		return mvc.perform(multipart("/cms/content/" + id + "/route")
			.file(new MockMultipartFile("file", "route.geojson", "application/json", file.getBytes()))
			.param("version", String.valueOf(version)).cookie(editor).with(csrf())).andExpect(status().is3xxRedirection()).andReturn();
	}

	/** Publishing itself comes with HG-05c. */
	private void publish(UUID id) {
		jdbc.update("update content_item set status = 'PUBLISHED', checked_at = current_date, reviewed_by = ?, reviewed_at = now(), "
				+ "published_at = now() where id = ?", editorId, id);
	}

	private String source(String type) throws Exception {
		return idFrom(send("/cms/sources", "type", type, "title", "TEST nguồn " + type + " " + tag, "url", "https://example.test/",
				"collectedBy", "TEST người thu thập").andReturn()).toString();
	}

	private String locality(String regionId) throws Exception {
		send("/cms/regions/" + regionId + "/localities", "nameVi", "TEST Làng " + tag, "nameEn", "TEST Village " + tag);
		return one("select id::text from locality where name_vi = ?", "TEST Làng " + tag);
	}

	private ResultActions search(String... filters) throws Exception {
		MockHttpServletRequestBuilder request = get("/cms/content").cookie(editor);
		for (int i = 0; i < filters.length; i += 2) {
			request.param(filters[i], filters[i + 1]);
		}
		return mvc.perform(request);
	}

	private ResultActions send(String url, String... fields) throws Exception {
		Map<String, String> last = new LinkedHashMap<>();
		for (int i = 0; i < fields.length; i += 2) {
			last.put(fields[i], fields[i + 1]);
		}
		MockHttpServletRequestBuilder request = post(url).cookie(editor).with(csrf());
		last.forEach(request::param);
		return mvc.perform(request);
	}

	private ResultActions open(String url) throws Exception {
		return mvc.perform(get(url).cookie(editor));
	}

	private UUID user(String role) {
		return jdbc.queryForObject("insert into cms_user (email, password_hash, roles) values (?, ?, array[?]) returning id",
				UUID.class, "test-" + UUID.randomUUID() + "@example.test", encoder.encode(PASSWORD), role);
	}

	private Cookie signIn(UUID user) throws Exception {
		String email = one("select email from cms_user where id = ?", user);
		return mvc.perform(post("/cms/login").with(csrf()).param("email", email).param("password", PASSWORD))
			.andExpect(redirectedUrl("/cms")).andReturn().getResponse().getCookie("HG_CMS");
	}

	private String regionId(String code) {
		return one("select id::text from region where code = ?", code);
	}

	private String title(UUID id) {
		return one("select title from translation where content_id = ? and locale = 'vi'", id);
	}

	private String state(UUID id) {
		return one("select status from content_item where id = ?", id);
	}

	private List<String> actions(UUID entityId) {
		return all("select action from audit_log where entity_id = ? order by created_at", entityId);
	}

	private String one(String sql, Object... args) {
		return jdbc.queryForObject(sql, String.class, args);
	}

	private List<String> all(String sql, Object... args) {
		return jdbc.queryForList(sql, String.class, args);
	}

	private int count(String sql, Object... args) {
		return jdbc.queryForObject(sql, Integer.class, args);
	}

	private static String[] concat(String[] first, String[] second) {
		String[] both = Arrays.copyOf(first, first.length + second.length);
		System.arraycopy(second, 0, both, first.length, second.length);
		return both;
	}

}
