package es.araujo.checktrans.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class LocationMigrationTest {

    private static final String URL = "jdbc:h2:mem:location-migration;MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

    private static final String INSERT = "insert into checklist_template_items "
            + "(item_order, required, created_at, id, phase_id, updated_at, code, item_type, description) "
            + "values (1, true, current_timestamp, ?, 1, current_timestamp, ?, ?, 'Item')";

    @Test
    void shouldAllowTheGpsTypeKeepingExistingItems() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(URL, "sa", "");
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        Flyway.configure().dataSource(dataSource).target("10").load().migrate();
        jdbcTemplate.execute("set referential_integrity false");
        jdbcTemplate.update(INSERT, 1, "A", "PHOTO");

        Flyway.configure().dataSource(dataSource).load().migrate();
        jdbcTemplate.update(INSERT, 2, "B", "GPS");

        assertEquals("PHOTO", jdbcTemplate.queryForObject(
                "select item_type from checklist_template_items where id = 1", String.class));
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(INSERT, 3, "C", "OTRO"));
    }
}
