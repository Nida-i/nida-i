package com.app.nidai.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.app.nidai.dto.AttendanceRequest;
import com.app.nidai.dto.VerseDto;
import com.app.nidai.entity.AttendanceStatus;
import com.app.nidai.entity.Chapter;
import com.app.nidai.entity.CourseSession;
import com.app.nidai.entity.Student;
import com.app.nidai.entity.Verse;
import com.app.nidai.exception.BusinessRuleException;
import com.app.nidai.exception.ConflictException;
import com.app.nidai.exception.NotFoundException;
import com.app.nidai.repository.AttendanceRepository;
import com.app.nidai.repository.CourseSessionRepository;
import com.app.nidai.repository.StudentRepository;
import com.app.nidai.repository.VerseRepository;

@ExtendWith(MockitoExtension.class)
public class StudentServiceTest {

    // 1. On "Mock" (simule) toutes les dépendances requises par le constructeur du Service
    @Mock
    private StudentRepository studentRepository;
    @Mock
    private VerseRepository verseRepository;
    @Mock
    private CourseSessionRepository courseSessionRepository;
    @Mock
    private AttendanceRepository attendanceRepository;

    // 2. On injecte automatiquement ces faux Repositories dans notre vrai Service
    @InjectMocks
    private StudentService studentService;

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

        // On vérifie que le VerseRepository n'a jamais été sollicité
        verify(verseRepository, never()).findByLearningIndexLessThanEqualOrderByLearningIndexAsc(anyInt());
    }

    @Test 
    void getValidatedVerses_ShouldReturnList_WhenStudentHasCursor() {
        // Arrange : On fabrique nos fausses données
        Student mockStudent = new Student();
        mockStudent.setShortId("MEMO-TEST");

        Chapter mockChapter = new Chapter();
        mockChapter.setNumber(60);

        Verse mockVerse = new Verse();
        mockVerse.setLearningIndex(10);
        mockVerse.setChapter(mockChapter);
        mockVerse.setVerseNumber(1);
        mockVerse.setIsEndOfChapter(false);

        mockStudent.setLastValidatedVerse(mockVerse);

        // On dicte au mock son comportement
        when(studentRepository.findByShortId("MEMO-TEST")).thenReturn(Optional.of(mockStudent));
        when(verseRepository.findByLearningIndexLessThanEqualOrderByLearningIndexAsc(10))
                .thenReturn(List.of(mockVerse));

        // Act : On exécute la méthode métier
        List<VerseDto> result = studentService.getValidatedVerses("MEMO-TEST");
        
        // Assert : On vérifie que le DTO est correctement mappé
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(60, result.get(0).chapterNumber());
        assertEquals(1, result.get(0).verseNumber());
        assertFalse(result.get(0).isEndOfChapter());
    }

    @Test
    void validateNextVerse_ShouldThrowBusinessRule_WhenCollectionIsCompleted() {
        when(studentRepository.findByShortId("MEMO-TEST")).thenReturn(Optional.of(new Student()));
        when(verseRepository.findByLearningIndex(1)).thenReturn(Optional.empty());

        BusinessRuleException exception = assertThrows(
            BusinessRuleException.class,
            () -> studentService.validateNextVerse("MEMO-TEST")
        );

        assertEquals("COLLECTION_COMPLETED", exception.getCode());
    }

    @Test
    void addAttendance_ShouldNameTheSession_WhenSessionNotFound() {
        AttendanceRequest request = new AttendanceRequest(99L, AttendanceStatus.PRESENT);
        when(studentRepository.findByShortId("MEMO-TEST")).thenReturn(Optional.of(new Student()));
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
        when(studentRepository.findByShortId("MEMO-TEST")).thenReturn(Optional.of(new Student()));
        when(courseSessionRepository.findById(1L)).thenReturn(Optional.of(new CourseSession()));
        when(attendanceRepository.existsByStudentShortIdAndCourseSessionId("MEMO-TEST", 1L)).thenReturn(true);

        ConflictException exception = assertThrows(
            ConflictException.class,
            () -> studentService.addAttendance("MEMO-TEST", request)
        );

        assertEquals("ATTENDANCE_ALREADY_RECORDED", exception.getCode());
    }
}
