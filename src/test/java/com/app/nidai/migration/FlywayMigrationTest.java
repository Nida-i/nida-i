package com.app.nidai.migration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.app.nidai.NidaIApplication;
import com.app.nidai.referentiel.SampleCollection;
import com.app.nidai.referentiel.Verse;
import com.app.nidai.referentiel.VerseReference;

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

        assertThat(appliedVersions()).containsExactly("1", "2", "3", "4");
        assertThat(groupColumns()).contains("target_palier").doesNotContain("taget_palier");
    }

    @Test
    void migrate_ShouldKeepData_WhenExistingDatabaseIsBaselined() {
        createDatabaseOfVersion010();

        flyway().baselineOnMigrate(true).load().migrate();

        assertThat(appliedVersions()).containsExactly("1", "2", "3", "4");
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

    @Test
    void migrate_ShouldKeepEveryPositionInLearningOrder_WhenVersesBecomeReferences() {
        flyway().target("2").load().migrate();
        createFormerCollectionWithOneStudentPerVerse();
        jdbc.update("INSERT INTO student (short_id, current_palier) VALUES ('NOUVEAU', 0)");

        flyway().load().migrate();

        List<VerseReference> positions = jdbc.query("""
                SELECT last_validated_poem, last_validated_verse FROM student
                WHERE short_id <> 'NOUVEAU' ORDER BY short_id::integer
                """, (row, number) -> new VerseReference(row.getInt(1), row.getInt(2)));
        assertThat(positions).isEqualTo(
                SampleCollection.create().learningOrder().stream().map(Verse::reference).toList());
        assertThat(jdbc.queryForMap("SELECT last_validated_poem, last_validated_verse FROM student WHERE short_id = 'NOUVEAU'"))
                .containsEntry("last_validated_poem", null)
                .containsEntry("last_validated_verse", null);
        assertThat(jdbc.queryForList("SELECT DISTINCT edition FROM student", String.class)).containsExactly("sample");
        assertThat(jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public'", String.class))
                .doesNotContain("chapter", "poem", "verse");
    }

    @Test
    void startup_ShouldLeaveDatabaseUntouched_WhenCollectionIsNotConfigured() {
        flyway().target("2").load().migrate();
        SpringApplicationBuilder application = new SpringApplicationBuilder(NidaIApplication.class)
                .web(WebApplicationType.NONE);
        String[] arguments = {
                "--app.collection.sample=false",
                "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                "--spring.datasource.username=" + POSTGRES.getUsername(),
                "--spring.datasource.password=" + POSTGRES.getPassword()};

        assertThatThrownBy(() -> application.run(arguments)).rootCause().hasMessageContaining("Recueil à préciser");

        assertThat(appliedVersions()).containsExactly("1", "2");
    }

    /** Le recueil tel que l'application le chargeait, et un élève arrivé à chacun des 600 vers. */
    private void createFormerCollectionWithOneStudentPerVerse() {
        jdbc.execute("""
                INSERT INTO poem (title) VALUES ('Poème unique');
                INSERT INTO chapter (number, title) SELECT n, 'Chapitre ' || n FROM generate_series(60, 1, -1) n;
                INSERT INTO verse (is_end_of_chapter, learning_index, verse_number, chapter_id, poem_id)
                    SELECT v = 10, (60 - c.number) * 10 + v, v, c.id, (SELECT id FROM poem)
                    FROM chapter c CROSS JOIN generate_series(1, 10) v;
                INSERT INTO student (short_id, current_palier, last_validated_verse_id)
                    SELECT learning_index::text, 0, id FROM verse;
                """);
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
