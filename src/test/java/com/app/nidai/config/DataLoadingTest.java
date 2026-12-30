package com.app.nidai.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import com.app.nidai.TestcontainersConfiguration;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class DataLoadingTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private CollectionLoader collectionLoader;

    @Test
    void startup_ShouldLoadCollectionOnly_ByDefault() {
        assertThat(count("chapter")).isEqualTo(60);
        assertThat(count("verse")).isEqualTo(600);
        assertThat(count("student")).isZero();
        assertThat(count("course_session")).isZero();
    }

    @Test
    void collectionLoader_ShouldDoNothing_WhenAlreadyLoaded() {
        collectionLoader.run();

        assertThat(count("verse")).isEqualTo(600);
    }

    @Nested
    @TestPropertySource(properties = "app.demo-data.enabled=true")
    class WithDemoData {

        @Autowired
        private JdbcTemplate demoJdbc;

        @Autowired
        private DemoDataLoader demoDataLoader;

        @Test
        void startup_ShouldLoadDemoStudentOnce_WhenEnabled() {
            demoDataLoader.run();

            Integer learningIndex = demoJdbc.queryForObject("""
                    SELECT v.learning_index FROM student s
                    JOIN verse v ON v.id = s.last_validated_verse_id
                    WHERE s.short_id = 'MEMO-TEST'
                    """, Integer.class);
            assertThat(learningIndex).isEqualTo(15);
            assertThat(demoJdbc.queryForObject("SELECT count(*) FROM course_session", Integer.class)).isEqualTo(2);
        }
    }

    private int count(String table) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }
}
