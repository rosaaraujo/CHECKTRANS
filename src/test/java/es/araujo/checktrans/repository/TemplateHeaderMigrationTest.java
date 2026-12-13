package es.araujo.checktrans.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class TemplateHeaderMigrationTest {

    private static final String URL = "jdbc:h2:mem:header-migration;MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

    @Test
    void shouldCopyEachHeaderToEveryVersionOfItsTemplate() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(URL, "sa", "");
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        Flyway.configure().dataSource(dataSource).target("1").load().migrate();
        jdbcTemplate.update("insert into checklist_templates (active, created_at, id, updated_at, code, name) "
                + "values (true, current_timestamp, 1, current_timestamp, 'T1', 'Plantilla')");
        for (int version = 1; version <= 2; version++) {
            jdbcTemplate.update("insert into checklist_template_versions "
                    + "(active_version, version_number, created_at, id, template_id, updated_at, status) "
                    + "values (?, ?, current_timestamp, ?, 1, current_timestamp, 'CREADA')",
                    version == 2, version, version);
        }
        jdbcTemplate.update("insert into checklist_template_headers "
                + "(header_order, required, created_at, template_id, updated_at, code, header_type, label) "
                + "values (1, true, current_timestamp, 1, current_timestamp, 'H1', 'TEXT', 'Matricula')");

        Flyway.configure().dataSource(dataSource).load().migrate();

        assertEquals(List.of(1L, 2L), jdbcTemplate.queryForList(
                "select version_id from checklist_template_headers where code = 'H1' order by version_id", Long.class));
    }
}
