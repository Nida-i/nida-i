package com.app.nidai.config;

import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.app.nidai.entity.Attendance;
import com.app.nidai.entity.AttendanceStatus;
import com.app.nidai.entity.CourseSession;
import com.app.nidai.entity.Student;
import com.app.nidai.entity.StudentGroup;
import com.app.nidai.repository.AttendanceRepository;
import com.app.nidai.repository.CourseSessionRepository;
import com.app.nidai.repository.StudentGroupRepository;
import com.app.nidai.repository.StudentRepository;
import com.app.nidai.service.EditionCatalog;

/**
 * Charge un groupe, des séances et un élève fictifs par édition du recueil : MEMO-TEST, puis MEMO-TEST2, etc.
 * Désactivé par défaut : à activer seulement en développement (app.demo-data.enabled=true).
 */
@Component
@ConditionalOnProperty(name = "app.demo-data.enabled", havingValue = "true")
public class DemoDataLoader implements CommandLineRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(DemoDataLoader.class);
    private static final int DEMO_VALIDATED_VERSES = 15;

    private final StudentGroupRepository studentGroupRepository;
    private final StudentRepository studentRepository;
    private final EditionCatalog catalog;
    private final CourseSessionRepository courseSessionRepository;
    private final AttendanceRepository attendanceRepository;

    public DemoDataLoader(StudentGroupRepository studentGroupRepository,
                          StudentRepository studentRepository,
                          EditionCatalog catalog,
                          CourseSessionRepository courseSessionRepository,
                          AttendanceRepository attendanceRepository) {
        this.studentGroupRepository = studentGroupRepository;
        this.studentRepository = studentRepository;
        this.catalog = catalog;
        this.courseSessionRepository = courseSessionRepository;
        this.attendanceRepository = attendanceRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (studentRepository.count() > 0) {
            return;
        }

        StudentGroup group = new StudentGroup();
        group.setName("Les Pionniers");
        group.setTargetPalier(2);
        studentGroupRepository.save(group);

        CourseSession firstSession = saveSession("Séance d'intégration - Groupe Pionniers");
        saveSession("Séance 02 - Groupe Pionniers");

        int number = 1;
        for (String edition : catalog.names()) {
            Student student = saveStudent(number == 1 ? "MEMO-TEST" : "MEMO-TEST" + number, edition, group);
            saveAttendance(student, firstSession);
            LOGGER.info("Données de démo chargées : élève {}, édition {}", student.getShortId(), edition);
            number++;
        }
    }

    private Student saveStudent(String shortId, String edition, StudentGroup group) {
        Student student = new Student();
        student.setShortId(shortId);
        student.setEdition(edition);
        student.setGroup(group);
        student.setCurrentPalier(0);
        // Avec le recueil fictif : 5e vers du chapitre 59
        catalog.get(edition).learningOrder().stream()
                .limit(DEMO_VALIDATED_VERSES)
                .reduce((previous, verse) -> verse)
                .ifPresent(verse -> student.setLastValidated(verse.reference()));
        return studentRepository.save(student);
    }

    private void saveAttendance(Student student, CourseSession session) {
        Attendance attendance = new Attendance();
        attendance.setStudent(student);
        attendance.setCourseSession(session);
        attendance.setStatus(AttendanceStatus.PRESENT);
        attendanceRepository.save(attendance);
    }

    private CourseSession saveSession(String title) {
        CourseSession session = new CourseSession();
        session.setSessionDate(LocalDate.now());
        session.setTitle(title);
        return courseSessionRepository.save(session);
    }
}
