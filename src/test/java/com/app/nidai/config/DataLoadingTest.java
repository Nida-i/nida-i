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
import com.app.nidai.service.StudentService;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class DataLoadingTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void startup_ShouldNotLoadDemoData_ByDefault() {
        assertThat(count("student")).isZero();
        assertThat(count("course_session")).isZero();
    }

    @Nested
    @TestPropertySource(properties = "app.demo-data.enabled=true")
    class WithDemoData {

        @Autowired
        private JdbcTemplate demoJdbc;

        @Autowired
        private DemoDataLoader demoDataLoader;

        @Autowired
        private StudentService studentService;

        @Test
        void startup_ShouldLoadDemoStudentOnce_WhenEnabled() {
            demoDataLoader.run();

            assertThat(studentService.getValidatedVerses("MEMO-TEST")).hasSize(15);
            assertThat(demoJdbc.queryForObject("SELECT count(*) FROM course_session", Integer.class)).isEqualTo(2);
        }
    }

    private int count(String table) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }
}
