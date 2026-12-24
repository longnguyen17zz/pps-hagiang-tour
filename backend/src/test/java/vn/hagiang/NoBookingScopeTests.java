package vn.hagiang;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/** Phase 1 is information only: no booking, payment, deposit or live availability. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class NoBookingScopeTests {

	static final Pattern FORBIDDEN = Pattern.compile(
			"booking|reservation|payment|deposit|checkout|invoice|refund|availability", Pattern.CASE_INSENSITIVE);

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	@Qualifier("requestMappingHandlerMapping")
	RequestMappingHandlerMapping mappings;

	@Test
	void databaseHasNoBookingTablesOrColumns() {
		List<String> names = jdbc.queryForList(
				"select table_name || '.' || column_name from information_schema.columns where table_schema = 'public'",
				String.class);
		assertThat(names).isNotEmpty().noneMatch(n -> FORBIDDEN.matcher(n).find());
	}

	@Test
	void apiHasNoBookingEndpoints() {
		Stream<String> paths = mappings.getHandlerMethods().keySet().stream().flatMap(m -> m.getPatternValues().stream());
		assertThat(paths).isNotEmpty().noneMatch(p -> FORBIDDEN.matcher(p).find());
	}

}
