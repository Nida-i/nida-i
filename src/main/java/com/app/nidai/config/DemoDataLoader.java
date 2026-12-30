package com.app.nidai.config;

import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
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
import com.app.nidai.repository.VerseRepository;

/**
 * Charge un groupe, un élève et des séances fictifs.
 * Désactivé par défaut : à activer seulement en développement (app.demo-data.enabled=true).
 */
@Component
@Order(2) // après le recueil : l'élève de démo y a une position
@ConditionalOnProperty(name = "app.demo-data.enabled", havingValue = "true")
public class DemoDataLoader implements CommandLineRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(DemoDataLoader.class);
    private static final int DEMO_LEARNING_INDEX = 15;

    private final StudentGroupRepository studentGroupRepository;
    private final StudentRepository studentRepository;
    private final VerseRepository verseRepository;
    private final CourseSessionRepository courseSessionRepository;
    private final AttendanceRepository attendanceRepository;

    public DemoDataLoader(StudentGroupRepository studentGroupRepository,
                          StudentRepository studentRepository,
                          VerseRepository verseRepository,
                          CourseSessionRepository courseSessionRepository,
                          AttendanceRepository attendanceRepository) {
        this.studentGroupRepository = studentGroupRepository;
        this.studentRepository = studentRepository;
        this.verseRepository = verseRepository;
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

        Student student = new Student();
        student.setShortId("MEMO-TEST");
        student.setGroup(group);
        student.setCurrentPalier(0);
        // 15e vers du parcours : 5e vers du chapitre 59
        verseRepository.findByLearningIndex(DEMO_LEARNING_INDEX).ifPresent(student::setLastValidatedVerse);
        studentRepository.save(student);

        CourseSession firstSession = saveSession("Séance d'intégration - Groupe Pionniers");
        saveSession("Séance 02 - Groupe Pionniers");

        Attendance attendance = new Attendance();
        attendance.setStudent(student);
        attendance.setCourseSession(firstSession);
        attendance.setStatus(AttendanceStatus.PRESENT);
        attendanceRepository.save(attendance);

        LOGGER.info("Données de démo chargées : élève {}", student.getShortId());
    }

    private CourseSession saveSession(String title) {
        CourseSession session = new CourseSession();
        session.setSessionDate(LocalDate.now());
        session.setTitle(title);
        return courseSessionRepository.save(session);
    }
}
