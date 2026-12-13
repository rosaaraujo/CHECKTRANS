package es.araujo.checktrans.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class ChecklistEditMigrationTest {

    private static final String URL = "jdbc:h2:mem:list-edit-migration;MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

    @Test
    void shouldGiveACodeToAdditionalItemsAndKeepLists() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(URL, "sa", "");
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        Flyway.configure().dataSource(dataSource).target("4").load().migrate();
        jdbcTemplate.update("insert into checklists (id, code, name, created_at, updated_at) "
                + "values (1, 'L1', 'Lista', current_timestamp, current_timestamp)");
        jdbcTemplate.update("insert into checklist_versions (id, checklist_id, version_number, created_at) "
                + "values (1, 1, 1, current_timestamp)");
        jdbcTemplate.update("insert into checklist_list_phases (id, version_id, code, name, phase_order) "
                + "values (1, 1, 'ADIC', 'Elementos adicionales', 1)");
        jdbcTemplate.update("insert into checklist_items (id, phase_id, description, item_order, observations) "
                + "values (7, 1, 'Extra', 1, 'Nota')");

        Flyway.configure().dataSource(dataSource).load().migrate();

        assertEquals("AD-7", jdbcTemplate.queryForObject(
                "select code from checklist_items where id = 7", String.class));
        assertEquals(0, jdbcTemplate.queryForObject("select count(*) from information_schema.columns "
                + "where lower(table_name) = 'checklist_items' and lower(column_name) = 'observations'",
                Integer.class));
    }
}
