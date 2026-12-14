package es.araujo.checktrans.repository;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class UserMigrationTest {

    private static final String URL = "jdbc:h2:mem:user-migration;MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

    private static final String INSERT = "insert into users "
            + "(username, full_name, password_hash, role, active, created_at, updated_at) "
            + "values (?, 'Nombre', 'hash', ?, true, current_timestamp, current_timestamp)";

    @Test
    void shouldCreateUsersTableWithUniqueNameAndKnownRoles() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(URL, "sa", "");
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);

        Flyway.configure().dataSource(dataSource).load().migrate();
        jdbcTemplate.update(INSERT, "ana", "ADMIN");

        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(INSERT, "ana", "VIEWER"));
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(INSERT, "luis", "OTRO"));
    }
}
