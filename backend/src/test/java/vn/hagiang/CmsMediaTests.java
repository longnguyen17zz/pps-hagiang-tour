package vn.hagiang;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;
import java.util.zip.CRC32;

import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import vn.hagiang.media.service.MediaService;

/** HG-06: UC-24, UC-27, and the photo rules of UC-04. Pictures are drawn by the test. */
class CmsMediaTests extends CmsContentTestBase {

	static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));

	@Value("${media.dir}")
	Path folder;

	@Autowired
	MediaService media;

	Cookie publisher;

	@BeforeEach
	void signInAsPublisher() throws Exception {
		publisher = signIn(user("PUBLISHER"));
	}

	// UC-24

	@Test
	void upload_UC24_storesTheOriginalAndSmallerCopies() throws Exception {
		byte[] file = picture("jpg", 3000, 1500);
		UUID id = idFrom(upload(file, "licenseExpiresAt", "2030-01-31", "sourceUrl", "https://example.test/a"));
		assertThat(one("select concat_ws('|', mime, width, height, author, license, license_expires_at, shows_people, consent_status, "
				+ "storage_key) from media_asset where id = ?", id))
			.isEqualTo("image/jpeg|3000|1500|TEST tác giả " + tag + "|TEST giấy phép|2030-01-31|f|NOT_NEEDED|" + id + ".jpg");
		assertThat(Files.readAllBytes(folder.resolve("original").resolve(id + ".jpg"))).isEqualTo(file);
		assertSize(shown(id, false), 2048, 1024);
		assertSize(shown(id, true), 480, 240);
		assertThat(actions(id)).containsExactly("MEDIA_UPLOADED");
		assertThat(one("select after::text from audit_log where entity_id = ?", id)).doesNotContain("tác giả");
		open("/cms/media/" + id).andExpect(status().isOk()).andExpect(content().string(containsString("3000 × 1500")));
	}

	@Test
	void upload_UC24_acceptsTransparentPngAndSmallPictures() throws Exception {
		UUID id = idFrom(upload(picture("png", 40, 30)));
		assertThat(one("select mime || storage_key from media_asset where id = ?", id)).isEqualTo("image/png" + id + ".png");
		assertSize(shown(id, false), 40, 30);
	}

	/** The corner that is red in the stored pixels, and where it has to end up. */
	@ParameterizedTest
	@CsvSource({ "1,80,40,0,0", "2,80,40,79,0", "3,80,40,79,39", "4,80,40,0,39", "5,40,80,0,0", "6,40,80,39,0", "7,40,80,39,79",
			"8,40,80,0,79" })
	void upload_UC24_turnsPhotosUprightAndDropsCameraData(int orientation, int width, int height, int x, int y) throws Exception {
		byte[] file = withExif(picture("jpg", 80, 40), orientation);
		assertThat(new String(file, StandardCharsets.ISO_8859_1)).contains("TEST-GPS");
		UUID id = idFrom(upload(file));
		assertThat(one("select width || 'x' || height from media_asset where id = ?", id)).isEqualTo(width + "x" + height);
		byte[] web = shown(id, false);
		assertThat(new String(web, StandardCharsets.ISO_8859_1)).doesNotContain("TEST-GPS", "Exif");
		BufferedImage image = ImageIO.read(new ByteArrayInputStream(web));
		assertSize(web, width, height);
		Color corner = new Color(image.getRGB(Math.clamp(x, 3, width - 4), Math.clamp(y, 3, height - 4)));
		assertThat(corner.getRed()).as("corner %s", corner).isGreaterThan(corner.getBlue() + 80);
	}

	@Test
	void upload_UC24_A1_refusesWhatIsNotAPhoto() throws Exception {
		byte[] real = picture("jpg", 300, 200);
		byte[] broken = Arrays.copyOf(real, 40);
		byte[] hugeClaim = picture("png", 10, 10);
		ByteBuffer.wrap(hugeClaim).putInt(16, 30_000).putInt(20, 30_000);
		CRC32 crc = new CRC32();
		crc.update(hugeClaim, 12, 17);
		ByteBuffer.wrap(hugeClaim).putInt(29, (int) crc.getValue());
		String[][] expected = { { "không phải ảnh" }, { "không phải ảnh" }, { "không phải ảnh" }, { "không phải ảnh" },
				{ "65 triệu điểm ảnh" }, { "Chọn file ảnh" }, { "tối đa 50 MB" } };
		byte[][] files = { "<script>alert(1)</script>".getBytes(), "<svg xmlns=\"http://www.w3.org/2000/svg\"/>".getBytes(),
				picture("gif", 20, 20), broken, hugeClaim, new byte[0], new byte[50 * 1024 * 1024 + 1] };
		List<String> before = stored();
		for (int i = 0; i < files.length; i++) {
			assertThat(upload(files[i]).getResponse().getContentAsString()).as("file " + i).contains(expected[i][0], "TEST tác giả " + tag);
		}
		assertThat(count("select count(*) from media_asset where author = ?", "TEST tác giả " + tag)).isZero();
		assertThat(stored()).isEqualTo(before);
	}

	/** 16 bits per channel take 8 bytes a pixel: read in lower resolution instead of filling the memory. */
	@Test
	void upload_UC24_readsDeepColorPicturesWithoutFillingTheMemory() throws Exception {
		BufferedImage deep = ImageTypeSpecifier.createInterleaved(ColorSpace.getInstance(ColorSpace.CS_sRGB), new int[] { 0, 1, 2, 3 },
				DataBuffer.TYPE_USHORT, true, false).createBufferedImage(6000, 4500);
		Graphics2D g = deep.createGraphics();
		g.setColor(new Color(ThreadLocalRandom.current().nextInt(0x1000000)));
		g.fillRect(0, 0, 6000, 4500);
		g.dispose();
		ByteArrayOutputStream file = new ByteArrayOutputStream();
		assertThat(ImageIO.write(deep, "png", file)).isTrue();
		UUID id = idFrom(upload(file.toByteArray()));
		assertThat(one("select width || 'x' || height from media_asset where id = ?", id)).isEqualTo("6000x4500");
		assertSize(shown(id, false), 2048, 1536);
	}

	@Test
	void upload_UC24_asksToTryAgainWhenOtherPhotosTakeTooLong() throws Exception {
		Semaphore processing = (Semaphore) ReflectionTestUtils.getField(media, "processing");
		Object wait = ReflectionTestUtils.getField(media, "queueWait");
		processing.acquire();
		ReflectionTestUtils.setField(media, "queueWait", Duration.ofMillis(50));
		try {
			assertThat(upload(picture("jpg", 30, 30)).getResponse().getContentAsString()).contains("Đang có nhiều ảnh", "TEST tác giả " + tag);
		}
		finally {
			ReflectionTestUtils.setField(media, "queueWait", wait);
			processing.release();
		}
		photo();
	}

	@Test
	void change_UC24_refusesToUndoWhatAColleagueSaved() throws Exception {
		UUID id = idFrom(upload(picture("jpg", 50, 50), "showsPeople", "true", "consentRef", "TEST-HS-1"));
		change(id, 0, "showsPeople", "true").andExpect(redirectedUrl("/cms/media/" + id));
		change(id, 0, "showsPeople", "true", "consentRef", "TEST-HS-1", "license", "TEST gõ dở").andExpect(status().isOk())
			.andExpect(content().string(allOf(containsString("Có người vừa sửa"), containsString("TEST gõ dở"))));
		assertThat(one("select consent_status || version from media_asset where id = ?", id)).isEqualTo("MISSING1");
		assertThat(actions(id)).containsExactly("MEDIA_UPLOADED", "MEDIA_CHANGED");
		assertThat(one("select after ->> 'also_changed' from audit_log where entity_id = ? and action = 'MEDIA_CHANGED'", id))
			.isEqualTo("[\"consent_ref\"]");
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = { "author|''|Nhập tác giả.", "license|' '|Nhập giấy phép", "showsPeople|''|có người hay không",
			"sourceUrl|javascript:alert(1)|Link gốc", "licenseExpiresAt|31/31/2027|không hợp lệ" })
	void upload_UC24_A2_refusesMissingRights(String field, String value, String message) throws Exception {
		assertThat(upload(picture("jpg", 30, 30), field, value).getResponse().getContentAsString()).contains(message);
		assertThat(count("select count(*) from media_asset where author = ?", "TEST tác giả " + tag)).isZero();
	}

	@Test
	void upload_UC24_neverUsesTheNameOfTheFile() throws Exception {
		UUID id = idFrom(mvc.perform(form(new MockMultipartFile("file", "../../evil.jsp", "image/jpeg", picture("jpg", 30, 30))))
			.andReturn());
		assertThat(folder.resolve("original/../../evil.jsp")).doesNotExist();
		assertThat(stored()).noneMatch(path -> path.contains("evil"));
		assertThat(folder.resolve("original").resolve(id + ".jpg")).exists();
	}

	@Test
	void upload_UC24_A4_pointsToThePhotoAlreadyThere() throws Exception {
		byte[] file = picture("jpg", 50, 50);
		UUID id = idFrom(upload(file));
		assertThat(upload(file).getResponse().getContentAsString()).contains("đã có trong thư viện", "/cms/media/" + id);
		assertThat(count("select count(*) from media_asset where author = ?", "TEST tác giả " + tag)).isEqualTo(1);
	}

	@Test
	void consent_UC24_A3_followsWhatWasEntered() throws Exception {
		UUID id = idFrom(upload(picture("jpg", 50, 50), "showsPeople", "true"));
		String sql = "select concat_ws('|', consent_status, consent_ref) from media_asset where id = ?";
		assertThat(one(sql, id)).isEqualTo("MISSING");
		change(id, "showsPeople", "true", "consentRef", "TEST-HS-1");
		assertThat(one(sql, id)).isEqualTo("OBTAINED|TEST-HS-1");
		change(id, "showsPeople", "false", "consentRef", "TEST-HS-1");
		assertThat(one(sql, id)).as("a number without a person is dropped").isEqualTo("NOT_NEEDED");
		assertThat(actions(id)).containsExactly("MEDIA_UPLOADED", "MEDIA_CHANGED", "MEDIA_CHANGED");
		assertThat(all("select coalesce(before::text, '') || after::text from audit_log where entity_id = ?", id))
			.noneMatch(entry -> entry.contains("TEST-HS-1"));
	}

	@Test
	void delete_UC24_A5_refusesAPhotoInUseAndRemovesTheFilesOtherwise() throws Exception {
		UUID photo = photo();
		UUID id = create("PLACE", complete("Có ảnh", photo));
		assertThat(send("/cms/media/" + photo + "/remove").andReturn().getFlashMap().get("error").toString())
			.contains("TEST Có ảnh " + tag);
		remove(id);
		send("/cms/media/" + photo + "/remove").andExpect(redirectedUrl("/cms/media"));
		assertThat(count("select count(*) from media_asset where id = ?", photo)).isZero();
		assertThat(stored()).noneMatch(path -> path.contains(photo.toString()));
		open("/cms/media/" + photo + "/file").andExpect(status().isNotFound());
	}

	@Test
	void search_UC24_filtersAndFeedsThePicker() throws Exception {
		UUID soon = idFrom(upload(picture("jpg", 50, 50), "licenseExpiresAt", TODAY.plusDays(10).toString()));
		UUID people = idFrom(upload(picture("jpg", 50, 50), "showsPeople", "true"));
		UUID plain = photo();
		String q = "?q=tac gia " + tag;
		open("/cms/media" + q).andExpect(status().isOk())
			.andExpect(content().string(allOf(containsString("/" + soon), containsString("/" + people), containsString("/" + plain))));
		open("/cms/media" + q + "&need=EXPIRING")
			.andExpect(content().string(allOf(containsString("/" + soon), not(containsString("/" + people)))));
		open("/cms/media" + q + "&need=CONSENT")
			.andExpect(content().string(allOf(containsString("/" + people), not(containsString("/" + soon)))));
		String picker = open("/cms/media/picker" + q).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		assertThat(picker).contains("data-id=\"" + plain + "\"").doesNotContain("<html", "<header");
		assertThat(picker.indexOf(plain.toString())).as("newest first").isLessThan(picker.indexOf(soon.toString()));
		open("/cms/media?need=NOPE&page=-1").andExpect(status().isOk());
	}

	// Photos of an item

	@Test
	void photos_UC03_keepTheirOrderAndTexts() throws Exception {
		UUID first = photo();
		UUID second = photo();
		UUID id = create("PLACE", place("Hai ảnh", "photos[0].mediaId", second.toString(), "photos[0].altVi", "TEST mô tả",
				"photos[0].captionVi", "TEST <b>chú thích</b>", "photos[0].illustrative", "true", "photos[1].mediaId", first.toString()));
		assertThat(all("select concat_ws('|', position, media_id, alt_vi, is_illustrative) from media_usage where content_id = ? "
				+ "order by position", id)).containsExactly("1|" + second + "|TEST mô tả|t", "2|" + first + "|f");
		open("/cms/content/" + id).andExpect(status().isOk())
			.andExpect(content().string(containsString("name=\"photos[1].mediaId\" data-name=\"mediaId\" value=\"" + first)));
		open("/cms/content/" + id + "/preview").andExpect(content().string(allOf(containsString("Ảnh minh họa."),
				containsString("TEST &lt;b&gt;chú thích"), containsString("Ảnh: TEST tác giả " + tag), containsString("alt=\"TEST mô tả\""))));
	}

	@Test
	void photos_UC03_refusesRowsWithoutAPhotoAndRepeats() throws Exception {
		String photo = photo().toString();
		send("/cms/content?kind=PLACE", place("Sai", "photos[0].altVi", "TEST"))
			.andExpect(content().string(containsString("Chọn ảnh cho mọi dòng ảnh.")));
		send("/cms/content?kind=PLACE", place("Sai", "photos[0].mediaId", photo, "photos[1].mediaId", photo))
			.andExpect(content().string(containsString("Mỗi ảnh chỉ gắn một lần")));
		send("/cms/content?kind=PLACE", place("Sai", "photos[0].mediaId", UUID.randomUUID().toString())).andExpect(status().isOk())
			.andExpect(content().string(containsString("vừa bị xóa")));
	}

	// UC-04

	@Test
	void publish_UC04_A2_A8_checksEveryPhoto() throws Exception {
		UUID expired = idFrom(upload(picture("jpg", 50, 50), "licenseExpiresAt", TODAY.minusDays(1).toString()));
		UUID people = idFrom(upload(picture("jpg", 50, 50), "showsPeople", "true"));
		UUID lastDay = idFrom(upload(picture("jpg", 50, 50), "licenseExpiresAt", TODAY.toString()));
		UUID id = create("PLACE", concat(complete("Ảnh lỗi", expired), new String[] { "en.title", "TEST Bad " + tag, "en.ready", "true",
				"photos[1].mediaId", people.toString(), "photos[1].altVi", "TEST", "photos[1].altEn", "TEST", "photos[2].mediaId",
				lastDay.toString(), "photos[2].altEn", "TEST" }));
		submit(id, 0);
		String error = publish(id, 0).getFlashMap().get("error").toString();
		String who = " (tác giả TEST tác giả " + tag + ") ";
		assertThat(error).isEqualTo("Ảnh 1" + who + "đã hết quyền sử dụng. Ảnh 1" + who + "thiếu mô tả tiếng Anh. Ảnh 2" + who
				+ "có người nhưng chưa có đồng ý. Ảnh 3" + who + "thiếu mô tả tiếng Việt.");
		assertThat(state(id)).isEqualTo("IN_REVIEW");
		as(publisher, () -> open("/cms/reviews/" + id).andExpect(content().string(containsString("đã hết quyền sử dụng"))));
	}

	@Test
	void publishedEdit_UC04_changesPublicPhotosOnlyWhenApproved() throws Exception {
		UUID old = photo();
		UUID fresh = photo();
		UUID id = create("PLACE", complete("Đổi ảnh", old));
		submit(id, 0);
		publish(id, 0);
		assertThat(state(id)).isEqualTo("PUBLISHED");
		save(id, 0, complete("Đổi ảnh", fresh));
		String used = "select media_id::text from media_usage where content_id = ?";
		assertThat(one(used, id)).isEqualTo(old.toString());
		assertThat(send("/cms/media/" + fresh + "/remove").andReturn().getFlashMap().keySet()).contains("error");
		submit(id, 1);
		as(publisher, () -> open("/cms/reviews/" + id).andExpect(content().string(allOf(containsString("Ảnh 1 › File ảnh"),
				containsString("/" + old + "/file?thumb=true"), containsString("/" + fresh + "/file?thumb=true")))));
		publish(id, 1);
		assertThat(one(used, id)).isEqualTo(fresh.toString());

		// The old photo is free to go, and restoring the first version copes with that.
		send("/cms/media/" + old + "/remove").andExpect(redirectedUrl("/cms/media"));
		open("/cms/content/" + id + "/preview?version=0").andExpect(status().isOk());
		as(publisher, () -> assertThat(send("/cms/reviews/" + id + "/restore", "version", "1", "from", "0").andReturn().getFlashMap()
			.get("warnings").toString()).contains("Có ảnh đã bị xóa"));
	}

	// UC-27

	@Test
	void home_UC27_remindsOfLicensesAndOverdueChecks() throws Exception {
		UUID expired = idFrom(upload(picture("jpg", 50, 50), "licenseExpiresAt", TODAY.minusDays(1).toString()));
		UUID soon = idFrom(upload(picture("jpg", 50, 50), "licenseExpiresAt", TODAY.plusDays(30).toString()));
		UUID later = idFrom(upload(picture("jpg", 50, 50), "licenseExpiresAt", TODAY.plusDays(31).toString()));
		UUID overdue = create("PLACE", concat(complete("Quá hạn", photo()), new String[] { "checkDueAt", TODAY.minusDays(1).toString() }));
		UUID dueToday = create("PLACE", concat(complete("Đến hạn", photo()), new String[] { "checkDueAt", TODAY.toString() }));
		for (UUID id : List.of(overdue, dueToday)) {
			submit(id, 0);
			publish(id, 0);
		}
		open("/cms").andExpect(status().isOk()).andExpect(content().string(allOf(containsString("/cms/media/" + expired),
				containsString("đã hết"), containsString("/cms/media/" + soon), not(containsString("/cms/media/" + later)),
				containsString("TEST Quá hạn " + tag), not(containsString("TEST Đến hạn " + tag)))));
		assertThat(state(overdue)).as("A1: only a reminder").isEqualTo("PUBLISHED");
		mvc.perform(get("/cms").cookie(signIn(user("ADMIN")))).andExpect(status().isOk())
			.andExpect(content().string(not(containsString("Bài quá hạn"))));
	}

	@Test
	void home_UC27_listsPublicPhotosThatLostTheirConsent() throws Exception {
		UUID photo = idFrom(upload(picture("jpg", 50, 50), "showsPeople", "true", "consentRef", "TEST-HS-1"));
		UUID id = create("PLACE", complete("Rút đồng ý", photo));
		submit(id, 0);
		publish(id, 0);
		assertThat(state(id)).isEqualTo("PUBLISHED");
		open("/cms").andExpect(content().string(not(containsString("/cms/media/" + photo))));
		change(photo, "showsPeople", "true");
		open("/cms").andExpect(content().string(containsString("/cms/media/" + photo)));
	}

	// Roles

	@ParameterizedTest
	@ValueSource(strings = { "/cms/media", "/cms/media/new", "/cms/media/picker" })
	void mediaPagesAreClosedToAdminOnlyAccountsAndStrangers(String path) throws Exception {
		mvc.perform(get(path).cookie(signIn(user("ADMIN")))).andExpect(status().isForbidden());
		mvc.perform(get(path)).andExpect(redirectedUrl("/cms/login"));
		open(path).andExpect(status().isOk());
	}

	@Test
	void files_areNotPublic() throws Exception {
		UUID id = photo();
		mvc.perform(get("/cms/media/" + id + "/file")).andExpect(redirectedUrl("/cms/login"));
		mvc.perform(get("/cms/media/" + id + "/file").cookie(signIn(user("ADMIN")))).andExpect(status().isForbidden());
		open("/cms/media/" + UUID.randomUUID()).andExpect(status().isNotFound());
	}

	// Helpers

	private UUID photo() throws Exception {
		return idFrom(upload(picture("jpg", 60, 40)));
	}

	/** A place with one photo and everything publishing asks for. */
	private String[] complete(String name, UUID photo) throws Exception {
		return place(name, "vi.ready", "true", "checkedAt", "2026-12-01", "sourceIds[0]", source("FIELD"), "photos[0].mediaId",
				photo.toString(), "photos[0].altVi", "TEST mô tả");
	}

	private MvcResult publish(UUID id, int version) throws Exception {
		MvcResult[] result = new MvcResult[1];
		as(publisher, () -> result[0] = send("/cms/reviews/" + id + "/publish", "version", String.valueOf(version)).andReturn());
		return result[0];
	}

	private MvcResult upload(byte[] file, String... fields) throws Exception {
		return mvc.perform(form(new MockMultipartFile("file", "TEST.jpg", "image/jpeg", file), fields)).andReturn();
	}

	private MockMultipartHttpServletRequestBuilder form(MockMultipartFile file, String... fields) {
		MockMultipartHttpServletRequestBuilder request = multipart("/cms/media").file(file);
		rights(fields).forEach(request::param);
		request.cookie(editor).with(csrf());
		return request;
	}

	private void change(UUID id, String... fields) throws Exception {
		change(id, Integer.parseInt(one("select version from media_asset where id = ?", id)), fields)
			.andExpect(redirectedUrl("/cms/media/" + id));
	}

	private ResultActions change(UUID id, int version, String... fields) throws Exception {
		return send("/cms/media/" + id, concat(new String[] { "version", String.valueOf(version) }, rights(fields).entrySet().stream()
			.flatMap(e -> Stream.of(e.getKey(), e.getValue())).toArray(String[]::new)));
	}

	private Map<String, String> rights(String... fields) {
		Map<String, String> all = new LinkedHashMap<>();
		all.put("author", "TEST tác giả " + tag);
		all.put("license", "TEST giấy phép");
		all.put("showsPeople", "false");
		for (int i = 0; i < fields.length; i += 2) {
			all.put(fields[i], fields[i + 1]);
		}
		return all;
	}

	/** Every file and folder kept for photos. */
	private List<String> stored() throws IOException {
		if (Files.notExists(folder)) {
			return List.of();
		}
		try (Stream<Path> all = Files.walk(folder)) {
			return all.map(Path::toString).sorted().toList();
		}
	}

	private byte[] shown(UUID id, boolean thumb) throws Exception {
		return open("/cms/media/" + id + "/file?thumb=" + thumb).andExpect(status().isOk())
			.andExpect(content().contentType("image/jpeg")).andReturn().getResponse().getContentAsByteArray();
	}

	private static void assertSize(byte[] file, int width, int height) throws IOException {
		BufferedImage image = ImageIO.read(new ByteArrayInputStream(file));
		assertThat(image.getWidth() + "x" + image.getHeight()).isEqualTo(width + "x" + height);
	}

	/** Blue with a red top left quarter. A random strip makes every picture a different file. */
	private static byte[] picture(String format, int width, int height) throws IOException {
		BufferedImage image = new BufferedImage(width, height,
				"png".equals(format) ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		g.setColor(Color.BLUE);
		g.fillRect(0, 0, width, height);
		g.setColor(Color.RED);
		g.fillRect(0, 0, width / 2, height / 2);
		g.dispose();
		for (int x = width / 4; x < width / 4 + Math.min(16, width / 4); x++) {
			int noise = ThreadLocalRandom.current().nextInt(0x1000000);
			for (int y = height * 3 / 4; y < height; y++) {
				image.setRGB(x, y, 0xFF000000 | noise);
			}
		}
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		assertThat(ImageIO.write(image, format, out)).isTrue();
		return out.toByteArray();
	}

	/** Puts a camera header with an orientation right after the JPEG start marker. */
	private static byte[] withExif(byte[] jpeg, int orientation) {
		byte[] note = "TEST-GPS".getBytes(StandardCharsets.US_ASCII);
		ByteBuffer header = ByteBuffer.allocate(4 + 6 + 8 + 2 + 12 + 4 + note.length);
		header.putShort((short) 0xFFE1).putShort((short) (header.capacity() - 2)).put("Exif\0\0".getBytes(StandardCharsets.US_ASCII));
		header.putShort((short) 0x4D4D).putShort((short) 42).putInt(8);
		header.putShort((short) 1).putShort((short) 0x0112).putShort((short) 3).putInt(1).putShort((short) orientation)
			.putShort((short) 0).putInt(0).put(note);
		return ByteBuffer.allocate(jpeg.length + header.capacity()).put(jpeg, 0, 2).put(header.array()).put(jpeg, 2, jpeg.length - 2)
			.array();
	}

}
