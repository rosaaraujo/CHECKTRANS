package es.araujo.checktrans.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class InspectionMigrationTest {

    private static final String URL = "jdbc:h2:mem:inspection-migration;MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

    @Test
    void shouldDeleteExecutionsButKeepLists() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(URL, "sa", "");
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        Flyway.configure().dataSource(dataSource).target("3").load().migrate();
        jdbcTemplate.update("insert into checklists "
                + "(id, code, name, inspector_name, check_date, status, created_at, updated_at) "
                + "values (1, 'L1', 'Lista', 'Ana', current_timestamp, 'DRAFT', current_timestamp, current_timestamp)");
        jdbcTemplate.update("insert into checklist_executions "
                + "(id, checklist_id, start_date_time, status, created_at, updated_at) "
                + "values (1, 1, current_timestamp, 'IN_PROGRESS', current_timestamp, current_timestamp)");

        Flyway.configure().dataSource(dataSource).load().migrate();

        assertEquals(1, count(jdbcTemplate, "checklists"));
        assertEquals(0, count(jdbcTemplate, "checklist_executions"));
    }

    private int count(JdbcTemplate jdbcTemplate, String table) {
        return jdbcTemplate.queryForObject("select count(*) from " + table, Integer.class);
    }
}
