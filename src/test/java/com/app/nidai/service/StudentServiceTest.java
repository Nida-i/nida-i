package com.app.nidai.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.app.nidai.dto.AttendanceRequest;
import com.app.nidai.dto.VerseDto;
import com.app.nidai.entity.AttendanceStatus;
import com.app.nidai.entity.CourseSession;
import com.app.nidai.entity.Student;
import com.app.nidai.exception.BusinessRuleException;
import com.app.nidai.exception.ConflictException;
import com.app.nidai.exception.NotFoundException;
import com.app.nidai.referentiel.Chapter;
import com.app.nidai.referentiel.Poem;
import com.app.nidai.referentiel.PoemCollection;
import com.app.nidai.referentiel.VerseReference;
import com.app.nidai.repository.AttendanceRepository;
import com.app.nidai.repository.CourseSessionRepository;
import com.app.nidai.repository.StudentRepository;

@ExtendWith(MockitoExtension.class)
public class StudentServiceTest {

    // 1. On "Mock" (simule) toutes les dépendances requises par le constructeur du Service
    @Mock
    private StudentRepository studentRepository;
    @Mock
    private CourseSessionRepository courseSessionRepository;
    @Mock
    private AttendanceRepository attendanceRepository;

    // 2. Le recueil est immuable et en mémoire : un vrai, tout petit, plutôt qu'un mock
    // Parcours : chapitre 2 (1:9, 1:10, 2:1 à 2:7), puis chapitre 1 (1:1 à 1:8)
    private final PoemCollection collection = new PoemCollection("test",
            List.of(new Poem(1, "A", 10), new Poem(2, "B", 7)),
            List.of(new Chapter(1, "Un", verses(1, 1, 2, 3, 4, 5, 6, 7, 8)),
                    new Chapter(2, "Deux", Stream.concat(verses(1, 9, 10).stream(),
                            verses(2, 1, 2, 3, 4, 5, 6).stream()).toList())));
    // Dans l'autre édition, le premier poème a un vers de plus : le parcours commence en 1:10
    private final PoemCollection otherCollection = new PoemCollection("other",
            List.of(new Poem(1, "A", 11), new Poem(2, "B", 7)),
            List.of(new Chapter(1, "Un", verses(1, 1, 2, 3, 4, 5, 6, 7, 8)),
                    new Chapter(2, "Deux", Stream.concat(verses(1, 10, 11).stream(),
                            verses(2, 1, 2, 3, 4, 5, 6).stream()).toList())));

    private StudentService studentService;

    @BeforeEach
    void createService() {
        studentService = new StudentService(
                studentRepository, new EditionCatalog(Map.of("a", collection, "b", otherCollection)),
                attendanceRepository, courseSessionRepository);
    }

    @Test 
    void getValidatedVerses_ShouldThrowException_WhenStudentNotFound() {
        // Arrange : On configure le mock pour qu'il retourne un Optional vide
        when(studentRepository.findByShortId("INCONNU")).thenReturn(Optional.empty());

        // Act & Assert : On vérifie que l'appel lève bien la bonne exception
        NotFoundException exception = assertThrows(
            NotFoundException.class,
            () -> studentService.getValidatedVerses("INCONNU")
        );

        assertEquals("Élève introuvable : INCONNU", exception.getMessage());
        assertEquals("STUDENT_NOT_FOUND", exception.getCode());
    }

    @Test
    void getValidatedVerses_ShouldBeEmpty_WhenStudentHasNoCursor() {
        when(studentRepository.findByShortId("MEMO-TEST")).thenReturn(Optional.of(newStudent("a")));

        assertEquals(List.of(), studentService.getValidatedVerses("MEMO-TEST"));
    }

    @Test
    void getValidatedVerses_ShouldFollowLearningOrder_UpToCursor() {
        when(studentRepository.findByShortId("MEMO-TEST")).thenReturn(Optional.of(studentAt(1, 1)));

        List<VerseDto> verses = studentService.getValidatedVerses("MEMO-TEST");

        assertEquals(10, verses.size());
        assertEquals(new VerseDto(2, 1, 9, false), verses.get(0));
        assertEquals(new VerseDto(2, 2, 7, true), verses.get(8));
        assertEquals(new VerseDto(1, 1, 1, false), verses.get(9));
    }

    @Test
    void validateNextVerse_ShouldFollowTheEditionOfTheStudent() {
        when(studentRepository.findByShortId("MEMO-TEST")).thenReturn(Optional.of(newStudent("b")));

        assertEquals(new VerseDto(2, 1, 10, false), studentService.validateNextVerse("MEMO-TEST"));
    }

    @Test
    void getValidatedVerses_ShouldFail_WhenEditionIsNotConfigured() {
        when(studentRepository.findByShortId("MEMO-TEST")).thenReturn(Optional.of(newStudent("c")));

        assertThrows(IllegalStateException.class, () -> studentService.getValidatedVerses("MEMO-TEST"));
    }

    @Test
    void getValidatedVerses_ShouldFail_WhenCursorIsNotInCollection() {
        when(studentRepository.findByShortId("MEMO-TEST")).thenReturn(Optional.of(studentAt(9, 1)));

        assertThrows(IllegalStateException.class, () -> studentService.getValidatedVerses("MEMO-TEST"));
    }

    @Test
    void validateNextVerse_ShouldStartWithLastChapter_WhenStudentHasNoCursor() {
        Student student = newStudent("a");
        when(studentRepository.findByShortId("MEMO-TEST")).thenReturn(Optional.of(student));

        assertEquals(new VerseDto(2, 1, 9, false), studentService.validateNextVerse("MEMO-TEST"));
        assertEquals(Optional.of(new VerseReference(1, 9)), student.getLastValidated());
        assertEquals(0, student.getCurrentPalier());
        verify(studentRepository).save(student);
    }

    @Test
    void validateNextVerse_ShouldIncreasePalier_WhenChapterIsCompleted() {
        Student student = studentAt(2, 6);
        when(studentRepository.findByShortId("MEMO-TEST")).thenReturn(Optional.of(student));

        assertEquals(new VerseDto(2, 2, 7, true), studentService.validateNextVerse("MEMO-TEST"));
        assertEquals(1, student.getCurrentPalier());
    }

    @Test
    void validateNextVerse_ShouldThrowBusinessRule_WhenCollectionIsCompleted() {
        when(studentRepository.findByShortId("MEMO-TEST")).thenReturn(Optional.of(studentAt(1, 8)));

        BusinessRuleException exception = assertThrows(
            BusinessRuleException.class,
            () -> studentService.validateNextVerse("MEMO-TEST")
        );

        assertEquals("COLLECTION_COMPLETED", exception.getCode());
    }

    @Test
    void addAttendance_ShouldNameTheSession_WhenSessionNotFound() {
        AttendanceRequest request = new AttendanceRequest(99L, AttendanceStatus.PRESENT);
        when(studentRepository.findByShortId("MEMO-TEST")).thenReturn(Optional.of(newStudent("a")));
        when(courseSessionRepository.findById(99L)).thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(
            NotFoundException.class,
            () -> studentService.addAttendance("MEMO-TEST", request)
        );

        assertEquals("SESSION_NOT_FOUND", exception.getCode());
        assertEquals("Séance introuvable : 99", exception.getMessage());
    }

    @Test
    void addAttendance_ShouldThrowConflict_WhenAlreadyRecorded() {
        AttendanceRequest request = new AttendanceRequest(1L, AttendanceStatus.PRESENT);
        when(studentRepository.findByShortId("MEMO-TEST")).thenReturn(Optional.of(newStudent("a")));
        when(courseSessionRepository.findById(1L)).thenReturn(Optional.of(new CourseSession()));
        when(attendanceRepository.existsByStudentShortIdAndCourseSessionId("MEMO-TEST", 1L)).thenReturn(true);

        ConflictException exception = assertThrows(
            ConflictException.class,
            () -> studentService.addAttendance("MEMO-TEST", request)
        );

        assertEquals("ATTENDANCE_ALREADY_RECORDED", exception.getCode());
    }

    private static Student studentAt(int poem, int verse) {
        Student student = newStudent("a");
        student.setLastValidated(new VerseReference(poem, verse));
        return student;
    }

    private static Student newStudent(String edition) {
        Student student = new Student();
        student.setEdition(edition);
        return student;
    }

    private static List<VerseReference> verses(int poem, int... verses) {
        return Arrays.stream(verses).mapToObj(verse -> new VerseReference(poem, verse)).toList();
    }
}
