package vn.hagiang;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** HG-04: rules the database itself must hold. Each test rolls back; all rows are test-only. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class ContentSchemaTests {

	@Autowired
	JdbcTemplate jdbc;

	UUID user;

	@BeforeEach
	void createUser() {
		user = insert("insert into cms_user (email, password_hash, roles) values ('test@example.test', 'TEST', '{EDITOR}')");
	}

	@Test
	void sevenRegionsInRouteOrder() {
		assertThat(jdbc.queryForList("select code from region order by sort_order", String.class))
			.containsExactly("HA_GIANG_CITY", "QUAN_BA", "YEN_MINH", "LUNG_CU", "DONG_VAN", "MEO_VAC", "DU_GIA");
	}

	@ParameterizedTest
	@ValueSource(strings = { "checked_at", "reviewed_by", "reviewed_at", "published_at" })
	void publish_UC04_A1_rejectsMissingReviewData(String missing) {
		UUID item = item("PLACE");
		publish(item);
		rejects("published_is_reviewed", "update content_item set " + missing + " = null where id = ?", item);
	}

	@Test
	void newContentIsDraft() {
		assertThat(jdbc.queryForObject("select status from content_item where id = ?", String.class, item("GUIDE")))
			.isEqualTo("DRAFT");
	}

	@Test
	void submit_UC03_rejectsSecondPendingFlow() {
		UUID item = item("PLACE");
		pendingFlow(item);
		rejects("approval_flow_one_pending", "insert into approval_flow (content_id, submitted_by) values (?, ?)", item, user);
	}

	@Test
	void submit_UC03_allowsNewFlowAfterRejection() {
		UUID item = item("PLACE");
		UUID first = pendingFlow(item);
		jdbc.update("update approval_flow set status = 'REJECTED', approver_id = ?, decided_at = now(), comment = 'TEST' where id = ?",
				user, first);
		assertThat(pendingFlow(item)).isNotEqualTo(first);
	}

	@ParameterizedTest
	@ValueSource(strings = { "null", "''", "'  '" })
	void reject_UC04_A4_requiresReason(String comment) {
		UUID flow = pendingFlow(item("PLACE"));
		rejects("rejection_has_reason", "update approval_flow set status = 'REJECTED', approver_id = ?, decided_at = now(), comment = "
				+ comment + " where id = ?", user, flow);
	}

	@Test
	void approve_UC04_requiresApprover() {
		UUID flow = pendingFlow(item("PLACE"));
		rejects("decision_is_recorded", "update approval_flow set status = 'APPROVED', decided_at = now() where id = ?", flow);
	}

	@ParameterizedTest
	@ValueSource(strings = { "update audit_log set action = 'X'", "delete from audit_log", "truncate audit_log" })
	void auditLog_FRCMS03_isAppendOnly(String statement) {
		insert("insert into audit_log (actor_id, action, entity) values (?, 'TEST', 'content_item')", user);
		rejects("append-only", statement);
	}

	@Test
	void slugIsUniquePerLocaleAndKind() {
		translate(item("PLACE"), "PLACE", "vi", "test-slug");
		translate(item("GUIDE"), "GUIDE", "vi", "test-slug");
		translate(item("PLACE"), "PLACE", "en", "test-slug");
		UUID other = item("PLACE");
		assertThatThrownBy(() -> translate(other, "PLACE", "vi", "test-slug")).hasMessageContaining("translation_locale_kind_slug_key");
	}

	@Test
	void placeMustBelongToAPlaceItem() {
		rejects("place_content_id_kind_fkey", "insert into place (content_id, category, region_id) values (?, 'CAVE', ?)",
				item("GUIDE"), region("DONG_VAN"));
	}

	@Test
	void localityMustBeInTheSameRegion() {
		UUID locality = insert("insert into locality (region_id, code, name_vi, name_en) values (?, 'TEST', 'TEST', 'TEST')",
				region("LUNG_CU"));
		rejects("place_region_id_locality_id_fkey",
				"insert into place (content_id, category, region_id, locality_id) values (?, 'VILLAGE', ?, ?)",
				item("PLACE"), region("DU_GIA"), locality);
	}

	@Test
	void serviceSubtypeMustMatchCategory() {
		rejects("category_and_subtype",
				"insert into service_listing (content_id, category, subtype, region_id, name) values (?, 'FOOD', 'HOTEL', ?, 'TEST')",
				item("SERVICE"), region("DONG_VAN"));
	}

	@Test
	void serviceStatusIsUnknownUntilReported() {
		UUID item = item("SERVICE");
		jdbc.update("insert into service_listing (content_id, category, region_id, name) values (?, 'STAY', ?, 'TEST')", item,
				region("DONG_VAN"));
		assertThat(jdbc.queryForObject("select operating_status from service_listing where content_id = ?", String.class, item))
			.isEqualTo("UNKNOWN");
	}

	@Test
	void mediaNeedsAuthorAndLicense() {
		rejects("media_asset_author_check", "insert into media_asset (storage_key, mime, width, height, checksum, author, license, "
				+ "shows_people) values ('TEST', 'image/webp', 1, 1, 'TEST', ' ', 'TEST', false)");
	}

	@Test
	void unknownRoleIsRejected() {
		rejects("cms_user_roles_check", "update cms_user set roles = '{ROOT}' where id = ?", user);
	}

	@Test
	void emailIsUniqueIgnoringCase() {
		rejects("cms_user_email_key", "insert into cms_user (email, password_hash) values ('TEST@example.test', 'TEST')");
	}

	@Test
	void nearbyPlacesAreFoundByDistance() {
		for (String lng : new String[] { "105.00", "105.01", "106.00" }) {
			jdbc.update("insert into place (content_id, category, region_id, location) values (?, 'OTHER', ?, "
					+ "'SRID=4326;POINT(" + lng + " 23)')", item("PLACE"), region("DONG_VAN"));
		}
		assertThat(jdbc.queryForObject(
				"select count(*) from place where ST_DWithin(location, 'SRID=4326;POINT(105 23)'::geography, 3000)", Integer.class))
			.isEqualTo(2);
	}

	private UUID insert(String sql, Object... args) {
		return jdbc.queryForObject(sql + " returning id", UUID.class, args);
	}

	private UUID item(String kind) {
		return insert("insert into content_item (kind, created_by) values (?, ?)", kind, user);
	}

	private void publish(UUID item) {
		jdbc.update("update content_item set status = 'PUBLISHED', checked_at = '2026-01-01', reviewed_by = ?, "
				+ "reviewed_at = now(), published_at = now() where id = ?", user, item);
	}

	private UUID pendingFlow(UUID item) {
		return insert("insert into approval_flow (content_id, submitted_by) values (?, ?)", item, user);
	}

	private void translate(UUID item, String kind, String locale, String slug) {
		jdbc.update("insert into translation (content_id, kind, locale, slug, title) values (?, ?, ?, ?, 'TEST')", item, kind,
				locale, slug);
	}

	private UUID region(String code) {
		return jdbc.queryForObject("select id from region where code = ?", UUID.class, code);
	}

	private void rejects(String rule, String sql, Object... args) {
		assertThatThrownBy(() -> jdbc.update(sql, args)).hasMessageContaining(rule);
	}

}
