package com.example.app;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.app.common.config.ClockConfig;
import com.example.app.common.config.JpaAuditingConfig;
import com.example.app.support.TestcontainersConfig;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/** Flyway 마이그레이션이 만든 스키마가 CONVENTIONS.md 12절의 COMMENT 규칙을 지키는지 검증한다. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
@Import({TestcontainersConfig.class, ClockConfig.class, JpaAuditingConfig.class})
class SchemaConventionTest {

    private static final String FLYWAY_HISTORY_TABLE = "flyway_schema_history";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("Flyway 이력 테이블을 뺀 모든 테이블에 COMMENT가 있다")
    void everyTable_hasComment() {
        List<String> tablesWithoutComment = jdbcTemplate.queryForList("""
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE'
                  AND table_name <> ? AND table_comment = ''
                """, String.class, FLYWAY_HISTORY_TABLE);

        assertThat(tablesWithoutComment).isEmpty();
    }

    @Test
    @DisplayName("Flyway 이력 테이블을 뺀 모든 컬럼에 COMMENT가 있다")
    void everyColumn_hasComment() {
        List<String> columnsWithoutComment = jdbcTemplate.queryForList("""
                SELECT CONCAT(c.table_name, '.', c.column_name)
                FROM information_schema.columns c
                JOIN information_schema.tables t
                  ON t.table_schema = c.table_schema AND t.table_name = c.table_name
                WHERE c.table_schema = DATABASE() AND t.table_type = 'BASE TABLE'
                  AND c.table_name <> ? AND c.column_comment = ''
                """, String.class, FLYWAY_HISTORY_TABLE);

        assertThat(columnsWithoutComment).isEmpty();
    }

    @Test
    @DisplayName("검사 대상 테이블이 실제로 있다(빈 스키마에서 위 검사가 그냥 통과하지 않도록)")
    void schema_hasMigratedTables() {
        List<String> tables = jdbcTemplate.queryForList("""
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE' AND table_name <> ?
                """, String.class, FLYWAY_HISTORY_TABLE);

        assertThat(tables).contains("test_time_audited_entities", "test_created_time_audited_entities");
    }
}
