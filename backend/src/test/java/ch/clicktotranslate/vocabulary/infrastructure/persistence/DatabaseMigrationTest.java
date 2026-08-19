package ch.clicktotranslate.vocabulary.infrastructure.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@TestPropertySource(
		properties = { "spring.datasource.url=jdbc:h2:mem:database-migration-test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
				"spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
				"spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=validate", "deepl.auth-key=test-key" })
class DatabaseMigrationTest {

	@Autowired
	private JdbcTemplate underTest;

	@MockitoBean
	private JwtDecoder jwtDecoder;

	private final TestContext testContext = new TestContext();

	@Test
	void given_empty_database_when_application_starts_then_flyway_creates_vocabulary_schema() {
		assertThat(testContext.tableExists("JPA_ENTRY_ENTITY")).isTrue();
		assertThat(testContext.tableExists("JPA_ENTRY_ENTITY_TRANSLATIONS")).isTrue();
		assertThat(testContext.tableExists("JPA_USAGE_ENTITY")).isTrue();
		assertThat(testContext.successfulMigrationCount()).isEqualTo(1);
	}

	private final class TestContext {

		private boolean tableExists(String tableName) {
			Integer count = underTest.queryForObject(
					"SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_NAME = ?",
					Integer.class, tableName);
			return count != null && count == 1;
		}

		private int successfulMigrationCount() {
			Integer count = underTest.queryForObject(
					"SELECT COUNT(*) FROM \"flyway_schema_history\" WHERE \"success\" = TRUE AND \"version\" = '1'",
					Integer.class);
			return count == null ? 0 : count;
		}

	}

}
