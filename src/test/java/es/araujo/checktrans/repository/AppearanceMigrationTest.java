package es.araujo.checktrans.repository;

import static org.junit.jupiter.api.Assertions.assertNull;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class AppearanceMigrationTest {

    private static final String URL = "jdbc:h2:mem:appearance-migration;MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

    @Test
    void shouldAddColorAndIconLeavingExistingRowsWithoutThem() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(URL, "sa", "");
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        Flyway.configure().dataSource(dataSource).target("8").load().migrate();
        jdbcTemplate.update("insert into checklist_templates (active, created_at, id, updated_at, code, name) "
                + "values (true, current_timestamp, 1, current_timestamp, 'T1', 'Plantilla')");
        jdbcTemplate.update("insert into checklist_template_versions "
                + "(active_version, version_number, created_at, id, template_id, updated_at, status) "
                + "values (true, 1, current_timestamp, 1, 1, current_timestamp, 'CREADA')");

        Flyway.configure().dataSource(dataSource).load().migrate();

        assertNull(jdbcTemplate.queryForObject(
                "select color from checklist_template_versions where id = 1", String.class));
        for (String table : new String[] {"checklist_phases", "checklist_versions", "checklist_list_phases",
                "checklist_execution_phases"}) {
            jdbcTemplate.queryForList("select color, icon from " + table);
        }
    }
}
