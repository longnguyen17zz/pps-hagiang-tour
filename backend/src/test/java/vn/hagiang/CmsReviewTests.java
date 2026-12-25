package vn.hagiang;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;

/** HG-05c: UC-04, UC-05. */
class CmsReviewTests extends CmsContentTestBase {

	UUID publisherId;

	Cookie publisher;

	String source;

	@Autowired
	TransactionTemplate transaction;

	@BeforeEach
	void signInAsPublisher() throws Exception {
		publisherId = user("PUBLISHER");
		publisher = signIn(publisherId);
		source = source("FIELD");
	}

	// UC-04

	@Test
	void publish_UC04_makesItPublicAndRecordsBothPeople() throws Exception {
		UUID id = submitted("Đèo");
		as(publisher, () -> {
			open("/cms/reviews").andExpect(status().isOk());
			open("/cms/reviews/" + id).andExpect(status().isOk())
				.andExpect(content().string(allOf(containsString("TEST Đèo " + tag), containsString("Đủ nguồn, ngày kiểm tra"))));
			send("/cms/reviews/" + id + "/publish", "version", "0").andExpect(redirectedUrl("/cms/reviews"));
		});
		assertThat(one("select concat_ws('|', status, reviewed_by, reviewed_at is not null, published_at is not null) "
				+ "from content_item where id = ?", id)).isEqualTo("PUBLISHED|" + publisherId + "|t|t");
		assertThat(one("select concat_ws('|', status, submitted_by, approver_id) from approval_flow where content_id = ?", id))
			.isEqualTo("APPROVED|" + editorId + "|" + publisherId);
		assertThat(one("select actor_id || ' ' || (after ->> 'submitted_by') from audit_log where entity_id = ? "
				+ "and action = 'CONTENT_PUBLISHED'", id)).isEqualTo(publisherId + " " + editorId);
		open("/cms/content/" + id).andExpect(content().string(not(containsString("chưa hiện ra công khai"))));
	}

	@Test
	void queue_UC04_listsWaitingItemsOldestFirst() throws Exception {
		UUID first = submitted("Gửi trước");
		UUID second = submitted("Gửi sau");
		as(publisher, () -> {
			String queue = queueFrom(first);
			assertThat(queue).contains("TEST Gửi trước " + tag, "TEST Gửi sau " + tag, one("select email from cms_user where id = ?", editorId));
			assertThat(queue.indexOf("/cms/reviews/" + first)).isLessThan(queue.indexOf("/cms/reviews/" + second));
		});
		publish(first, 0);
		as(publisher, () -> assertThat(queueFrom(second)).doesNotContain("/cms/reviews/" + first));
	}

	/** Pages from the one holding this item on; other tests leave items waiting too. */
	private String queueFrom(UUID id) throws Exception {
		StringBuilder pages = new StringBuilder();
		for (int page = 0; page < 50; page++) {
			String html = open("/cms/reviews?page=" + page).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
			if (html.contains("/cms/reviews/" + id) || !pages.isEmpty()) {
				pages.append(html);
			}
			if (!html.contains("page=" + (page + 1))) {
				break;
			}
		}
		assertThat(pages).as("item in the queue").isNotEmpty();
		return pages.toString();
	}

	@Test
	void publish_UC25_A3_keepsAPublicItemFromLosingItsLastSource() throws Exception {
		UUID id = published("Mất nguồn");
		save(id, 0, complete("Mất nguồn", "sourceIds[0]", ""));
		submit(id, 1);
		assertThat(errorOf(publish(id, 1))).contains("Thiếu nguồn");
		assertThat(one("select source_id::text from content_source where content_id = ?", id)).isEqualTo(source);
	}

	@Test
	void publish_UC27_newCheckDateEndsTheReminder() throws Exception {
		UUID id = published("Hết hạn", "checkedAt", "2026-01-01", "checkDueAt", "2026-02-01");
		open("/cms").andExpect(content().string(containsString("TEST Hết hạn " + tag)));
		save(id, 0, complete("Hết hạn", "checkedAt", LocalDate.now().minusDays(1).toString(), "checkDueAt",
				LocalDate.now().plusDays(90).toString())).andExpect(status().is3xxRedirection());
		submit(id, 1);
		publish(id, 1);
		open("/cms").andExpect(content().string(not(containsString("TEST Hết hạn " + tag))));
	}

	/** The save starts first but has to wait for the publish, so it is not part of what was published. */
	@Test
	void save_UC04_thatWaitedForAPublishCountsAsANewEdit() throws Exception {
		UUID id = published("Chen ngang");
		CompletableFuture<Void> save = transaction.execute(tx -> {
			jdbc.queryForList("select id from content_item where id = ? for update", id);
			CompletableFuture<Void> waiting = CompletableFuture.runAsync(() -> {
				try {
					save(id, 0, complete("Bản chen ngang"));
				}
				catch (Exception ex) {
					throw new IllegalStateException(ex);
				}
			});
			await("the save to wait for our lock", () -> count("select count(*) from pg_locks where not granted") > 0);
			jdbc.update("update content_item set published_at = clock_timestamp() where id = ?", id);
			return waiting;
		});
		save.get(20, TimeUnit.SECONDS);
		open("/cms/content/" + id).andExpect(content().string(containsString("chưa hiện ra công khai")));
		submit(id, 1);
		assertThat(count("select count(*) from approval_flow where content_id = ? and status = 'PENDING'", id)).isEqualTo(1);
	}

	private static void await(String what, BooleanSupplier done) {
		long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
		while (!done.getAsBoolean()) {
			assertThat(System.nanoTime()).as("waiting for " + what).isLessThan(end);
			LockSupport.parkNanos(20_000_000);
		}
	}

	@Test
	void publish_UC04_allowsReviewingOnesOwnWork() throws Exception {
		editor = publisher;
		UUID id = submitted("Tự duyệt");
		publish(id, 0);
		assertThat(state(id)).isEqualTo("PUBLISHED");
	}

	@Test
	void publish_UC04_A1_A7_refusesWhatIsIncomplete() throws Exception {
		String future = LocalDate.now().plusDays(3).toString();
		String[][] cases = { { "Thiếu nguồn", "sourceIds[0]", "" }, { "Thiếu ngày kiểm tra", "checkedAt", "" },
				{ "tương lai", "checkedAt", future }, { "Chưa ngôn ngữ nào", "vi.ready", "false" } };
		for (int i = 0; i < cases.length; i++) {
			UUID id = create("PLACE", complete("Thiếu " + i, cases[i][1], cases[i][2]));
			submit(id, 0);
			assertThat(errorOf(publish(id, 0))).contains(cases[i][0]);
			assertThat(state(id)).isEqualTo("IN_REVIEW");
		}
	}

	@Test
	void publish_UC04_A3_decidesOnlyOnce() throws Exception {
		UUID id = submitted("Một lần");
		publish(id, 0);
		assertThat(errorOf(publish(id, 0))).contains("không còn chờ duyệt", "Đã publish");
		assertThat(errorOf(reject(id, 0, "TEST"))).contains("không còn chờ duyệt");
		assertThat(actions(id)).filteredOn("CONTENT_PUBLISHED"::equals).hasSize(1);
	}

	@Test
	void publish_UC04_refusesAVersionTheReviewerHasNotSeen() throws Exception {
		UUID id = submitted("Đổi giữa chừng");
		withdraw(id);
		save(id, 0, complete("Đổi giữa chừng"));
		submit(id, 1);
		assertThat(errorOf(publish(id, 0))).contains("bản mới hơn");
		assertThat(state(id)).isEqualTo("IN_REVIEW");
	}

	@Test
	void reject_UC04_A4_needsAReasonAndReturnsTheDraft() throws Exception {
		UUID id = submitted("Trả lại");
		assertThat(errorOf(reject(id, 0, "  "))).contains("Nhập lý do");
		assertThat(state(id)).isEqualTo("IN_REVIEW");
		reject(id, 0, "TEST thiếu ảnh");
		assertThat(state(id)).isEqualTo("DRAFT");
		assertThat(one("select concat_ws('|', status, approver_id, comment) from approval_flow where content_id = ?", id))
			.isEqualTo("REJECTED|" + publisherId + "|TEST thiếu ảnh");
		open("/cms/content/" + id).andExpect(content().string(containsString("TEST thiếu ảnh")));
		submit(id, 0);
		open("/cms/content/" + id).andExpect(content().string(not(containsString("TEST thiếu ảnh"))));
	}

	@Test
	void publishedEdit_UC04_showsChangesAndReplacesThePublicVersionOnlyWhenApproved() throws Exception {
		String other = source("OFFICIAL");
		UUID id = published("Bản đầu");
		save(id, 0, complete("Bản hai", "sourceIds[0]", other, "place.visitMinutesMin", "20"));
		submit(id, 1);
		as(publisher, () -> open("/cms/reviews/" + id).andExpect(content().string(allOf(
				containsString("Tiếng Việt › Tiêu đề"), containsString("TEST Bản đầu " + tag), containsString("TEST Bản hai " + tag),
				containsString("TEST nguồn FIELD " + tag), containsString("TEST nguồn OFFICIAL " + tag),
				containsString("Tham quan ít nhất (phút)"), not(containsString("Địa điểm › Loại"))))));

		reject(id, 1, "TEST chưa ổn");
		assertThat(state(id) + title(id)).isEqualTo("PUBLISHEDTEST Bản đầu " + tag);
		open("/cms/content/" + id).andExpect(content().string(containsString("TEST Bản hai " + tag)));

		submit(id, 1);
		publish(id, 1);
		assertThat(title(id)).isEqualTo("TEST Bản hai " + tag);
		assertThat(all("select source_id::text from content_source where content_id = ?", id)).containsExactly(other);
	}

	@Test
	void publish_UC04_A6_batchHandlesEachItemOnItsOwn() throws Exception {
		UUID good = submitted("Lô đạt");
		UUID bad = create("PLACE", complete("Lô thiếu", "sourceIds[0]", ""));
		submit(bad, 0);
		UUID last = submitted("Lô đạt nữa");
		as(publisher, () -> {
			MvcResult result = mvc.perform(post("/cms/reviews/publish").cookie(editor)
				.with(csrf())
				.param("pick", good + ":0", bad + ":0", last + ":0", UUID.randomUUID() + ":0")).andReturn();
			assertThat(result.getFlashMap().get("notice")).isEqualTo("Đã publish 2 bài.");
			assertThat(result.getFlashMap().get("refused").toString()).contains("TEST Lô thiếu " + tag + ": Thiếu nguồn.", "đã bị xóa");
			assertThat(errorOf(send("/cms/reviews/publish").andReturn())).contains("Chọn ít nhất một bài");
			send("/cms/reviews/publish", "pick", "nonsense").andExpect(status().isBadRequest());
		});
		assertThat(state(good) + state(bad) + state(last)).isEqualTo("PUBLISHEDIN_REVIEWPUBLISHED");
		assertThat(all("select distinct batch_id::text from approval_flow where content_id in (?, ?)", good, last)).hasSize(1)
			.doesNotContainNull();
	}

	@ParameterizedTest
	@ValueSource(strings = { "EDITOR", "ADMIN" })
	void review_UC04_A5_isClosedToOthers(String role) throws Exception {
		UUID id = submitted("Quyền");
		as(signIn(user(role)), () -> {
			for (String path : new String[] { "/cms/reviews", "/cms/reviews/" + id, "/cms/reviews/" + id + "/unpublish" }) {
				open(path).andExpect(status().isForbidden());
			}
			for (String action : new String[] { "publish", "reject", "unpublish", "restore" }) {
				send("/cms/reviews/" + id + "/" + action, "version", "0", "reason", "TEST", "from", "0")
					.andExpect(status().isForbidden());
			}
			send("/cms/reviews/publish", "pick", id + ":0").andExpect(status().isForbidden());
		});
		assertThat(state(id)).isEqualTo("IN_REVIEW");
	}

	// D-19

	@Test
	void slug_D19_oldAddressesLeadToTheItemUntilTheyAreUsedAgain() throws Exception {
		UUID id = published("Tên cũ");
		assertThat(redirects(id)).isEmpty();
		save(id, 0, complete("Tên mới"));
		assertThat(redirects(id)).as("not approved yet").isEmpty();
		submit(id, 1);
		publish(id, 1);
		assertThat(redirects(id)).containsExactly("vi test-ten-cu-" + tag);

		// Back to the first name: that address is live, the second one redirects.
		save(id, 1, complete("Tên cũ"));
		submit(id, 2);
		publish(id, 2);
		assertThat(redirects(id)).containsExactly("vi test-ten-moi-" + tag);

		// Another item may take a retired address.
		UUID other = published("Tên mới");
		assertThat(redirects(id)).isEmpty();
		assertThat(redirects(other)).isEmpty();
	}

	@Test
	void publish_UC03_A4_checksTheAddressAgain() throws Exception {
		UUID id = submitted("Giành chỗ");
		UUID rival = published("Khác");
		jdbc.update("update translation set slug = 'tam-' || ? where content_id = ?", tag, id);
		jdbc.update("update translation set slug = ? where content_id = ?", "test-gianh-cho-" + tag, rival);
		assertThat(errorOf(publish(id, 0))).contains("đã được bài");
		assertThat(state(id)).isEqualTo("IN_REVIEW");
	}

	// UC-05

	@Test
	void unpublish_UC05_archivesWithAReasonAndCancelsAPendingEdit() throws Exception {
		UUID id = published("Gỡ");
		create("ITINERARY", "vi.title", "TEST lịch " + tag, "itinerary.days[0].stops[0].placeId", id.toString());
		save(id, 0, complete("Gỡ bản sửa"));
		submit(id, 1);
		as(publisher, () -> open("/cms/reviews/" + id + "/unpublish").andExpect(status().isOk())
			.andExpect(content().string(allOf(containsString("TEST lịch " + tag), containsString("sẽ bị rút khỏi hàng chờ")))));

		assertThat(errorOf(unpublish(id, ""))).as("A3").contains("Nhập lý do");
		assertThat(state(id)).isEqualTo("PUBLISHED");
		unpublish(id, "TEST sai thông tin");
		assertThat(state(id)).isEqualTo("ARCHIVED");
		assertThat(all("select status from approval_flow where content_id = ? order by submitted_at", id))
			.containsExactly("APPROVED", "CANCELLED");
		assertThat(one("select after ->> 'reason' from audit_log where entity_id = ? and action = 'CONTENT_UNPUBLISHED'", id))
			.isEqualTo("TEST sai thông tin");
		open("/cms/content/" + id).andExpect(content().string(containsString("TEST Gỡ bản sửa " + tag)));
		assertThat(errorOf(unpublish(id, "TEST"))).contains("không còn publish");
	}

	@Test
	void restore_UC05_A1_bringsAnArchivedItemBackAsADraft() throws Exception {
		UUID id = published("Bản gốc");
		save(id, 0, complete("Bản sau"));
		submit(id, 1);
		publish(id, 1);
		unpublish(id, "TEST");
		open("/cms/content/" + id + "/versions").andExpect(status().isOk())
			.andExpect(content().string(allOf(containsString("TEST Bản gốc " + tag), not(containsString("/restore")))));
		open("/cms/content/" + id + "/preview?version=0").andExpect(content().string(containsString("TEST Bản gốc " + tag)));
		as(publisher, () -> open("/cms/content/" + id + "/versions").andExpect(content().string(containsString("/restore"))));

		restore(id, 1, 0);
		assertThat(state(id) + " " + title(id)).isEqualTo("DRAFT TEST Bản gốc " + tag);
		assertThat(count("select count(*) from content_revision where content_id = ?", id)).isEqualTo(3);
		assertThat(one("select after ->> 'restored_from' from audit_log where entity_id = ? and action = 'CONTENT_RESTORED'", id))
			.isEqualTo("0");
		submit(id, 2);
		publish(id, 2);
		assertThat(state(id)).isEqualTo("PUBLISHED");
		assertThat(redirects(id)).containsExactly("vi test-ban-sau-" + tag);
	}

	@Test
	void restore_UC05_A1_keepsThePublicVersionOfAPublishedItem() throws Exception {
		UUID id = published("Một");
		save(id, 0, complete("Hai"));
		submit(id, 1);
		assertThat(errorOf(restore(id, 1, 0))).contains("đang chờ duyệt");
		publish(id, 1);
		assertThat(errorOf(restore(id, 0, 0))).contains("bản mới hơn");
		restore(id, 1, 0);
		assertThat(state(id) + " " + title(id)).isEqualTo("PUBLISHED TEST Hai " + tag);
		open("/cms/content/" + id)
			.andExpect(content().string(allOf(containsString("TEST Một " + tag), containsString("chưa hiện ra công khai"))));
	}

	@Test
	void restore_UC05_leavesOutWhatNoLongerExists() throws Exception {
		UUID place = create("PLACE", place("Điểm mất"));
		String[] now = { "vi.title", "TEST lịch " + tag, "itinerary.days[0].titleVi", "TEST" };
		UUID id = create("ITINERARY", concat(now, new String[] { "sourceIds[0]", source, "itinerary.days[0].stops[0].placeId",
				place.toString() }));
		save(id, 0, now);
		remove(place);
		send("/cms/sources/" + source + "/remove").andExpect(redirectedUrl("/cms/sources"));
		open("/cms/content/" + id + "/preview?version=0").andExpect(status().isOk());

		assertThat(restore(id, 1, 0).getFlashMap().get("warnings").toString()).contains("nguồn đã bị xóa", "Ngày 1");
		assertThat(one("select s.note_vi from itinerary_stop s join itinerary_day d on d.id = s.day_id where d.itinerary_id = ?", id))
			.isEqualTo("(địa điểm đã bị xóa)");
	}

	@Test
	void unpublish_UC05_releasesTheRegionForANewIntroduction() throws Exception {
		jdbc.update("update region set content_id = null where code = 'LUNG_CU'");
		String[] fields = { "vi.title", "TEST Lũng Cú " + tag, "vi.ready", "true", "checkedAt", "2026-12-01", "sourceIds[0]", source,
				"regionId", regionId("LUNG_CU") };
		UUID id = create("REGION", fields);
		submit(id, 0);
		publish(id, 0);
		unpublish(id, "TEST");
		assertThat(one("select content_id::text from region where code = 'LUNG_CU'")).isNull();
		restore(id, 0, 0);
		assertThat(one("select content_id::text from region where code = 'LUNG_CU'")).isEqualTo(id.toString());
	}

	@Test
	void unknownIdsAndVersionsAreNotFound() throws Exception {
		UUID id = published("Có thật");
		as(publisher, () -> {
			open("/cms/reviews/" + UUID.randomUUID()).andExpect(status().isNotFound());
			send("/cms/reviews/" + UUID.randomUUID() + "/publish", "version", "0").andExpect(status().isNotFound());
			send("/cms/reviews/" + id + "/restore", "version", "0", "from", "9").andExpect(status().isNotFound());
			open("/cms/content/" + id + "/preview?version=9").andExpect(status().isNotFound());
		});
	}

	// Helpers

	private MvcResult asPublisher(UUID id, String action, String... fields) throws Exception {
		MvcResult[] result = new MvcResult[1];
		as(publisher, () -> result[0] = send("/cms/reviews/" + id + "/" + action, fields).andExpect(status().is3xxRedirection())
			.andReturn());
		return result[0];
	}

	private MvcResult publish(UUID id, int version) throws Exception {
		return asPublisher(id, "publish", "version", String.valueOf(version));
	}

	private MvcResult reject(UUID id, int version, String reason) throws Exception {
		return asPublisher(id, "reject", "version", String.valueOf(version), "reason", reason);
	}

	private MvcResult unpublish(UUID id, String reason) throws Exception {
		return asPublisher(id, "unpublish", "reason", reason);
	}

	private MvcResult restore(UUID id, int version, int from) throws Exception {
		return asPublisher(id, "restore", "version", String.valueOf(version), "from", String.valueOf(from));
	}

	private static String errorOf(MvcResult result) {
		return String.valueOf(result.getFlashMap().get("error"));
	}

	/** A place that has everything publishing asks for. */
	private String[] complete(String name, String... extra) {
		return place(name, concat(new String[] { "vi.ready", "true", "checkedAt", "2026-12-01", "sourceIds[0]", source }, extra));
	}

	private UUID submitted(String name, String... extra) throws Exception {
		UUID id = create("PLACE", complete(name, extra));
		submit(id, 0);
		return id;
	}

	private UUID published(String name, String... extra) throws Exception {
		UUID id = submitted(name, extra);
		publish(id, 0);
		assertThat(state(id)).isEqualTo("PUBLISHED");
		return id;
	}

	private List<String> redirects(UUID id) {
		return all("select locale || ' ' || old_slug from slug_redirect where content_id = ? order by 1", id);
	}

}
