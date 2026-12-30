package com.app.nidai.migration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Vérifie les migrations sur une base neuve et sur une base créée avant Flyway (version 0.1.0).
 */
@Testcontainers
class FlywayMigrationTest {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    private DriverManagerDataSource dataSource;
    private JdbcTemplate jdbc;

    @BeforeEach
    void emptyDatabase() {
        dataSource = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("DROP SCHEMA public CASCADE");
        jdbc.execute("CREATE SCHEMA public");
    }

    @Test
    void migrate_ShouldApplyEveryMigration_WhenDatabaseIsEmpty() {
        flyway().load().migrate();

        assertThat(appliedVersions()).containsExactly("1", "2");
        assertThat(groupColumns()).contains("target_palier").doesNotContain("taget_palier");
    }

    @Test
    void migrate_ShouldKeepData_WhenExistingDatabaseIsBaselined() {
        createDatabaseOfVersion010();

        flyway().baselineOnMigrate(true).load().migrate();

        assertThat(appliedVersions()).containsExactly("1", "2");
        assertThat(jdbc.queryForObject("SELECT target_palier FROM student_group WHERE name = 'Groupe A'", Integer.class))
                .isEqualTo(2);
    }

    @Test
    void migrate_ShouldRefuse_WhenExistingDatabaseIsNotBaselined() {
        createDatabaseOfVersion010();
        Flyway flyway = flyway().load();

        assertThatThrownBy(flyway::migrate).isInstanceOf(FlywayException.class);
        assertThat(groupColumns()).contains("taget_palier");
    }

    private FluentConfiguration flyway() {
        return Flyway.configure().dataSource(dataSource);
    }

    /** Le schéma de la 0.1.0, sans historique Flyway, avec une donnée à conserver. */
    private void createDatabaseOfVersion010() {
        new ResourceDatabasePopulator(new ClassPathResource("db/migration/V1__initial_schema.sql")).execute(dataSource);
        jdbc.update("INSERT INTO student_group (name, taget_palier) VALUES ('Groupe A', 2)");
    }

    private List<String> appliedVersions() {
        return jdbc.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank", String.class);
    }

    private List<String> groupColumns() {
        return jdbc.queryForList(
                "SELECT column_name FROM information_schema.columns WHERE table_name = 'student_group'", String.class);
    }
}
