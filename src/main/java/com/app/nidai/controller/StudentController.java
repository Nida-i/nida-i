package com.app.nidai.controller;

import java.util.List;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.app.nidai.dto.AttendanceDto;
import com.app.nidai.dto.AttendanceRequest;
import com.app.nidai.dto.VerseDto;
import com.app.nidai.service.StudentService;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;

/** Les erreurs sont traduites par {@link ApiExceptionHandler}. */
@RestController
@RequestMapping(value = "api/students/{shortId}", produces = "application/json")
public class StudentController {

    private static final String PROBLEM_JSON = "application/problem+json";

    private final StudentService studentService;

    // Injection par constructeur (comme vu précédemment)
    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/acquis")
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Élève introuvable",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<List<VerseDto>> getValidatedVerses(@PathVariable String shortId) {
        return ResponseEntity.ok(studentService.getValidatedVerses(shortId));
    }

    @GetMapping("/attendances")
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Élève introuvable",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<List<AttendanceDto>> getStudentAttendances(@PathVariable String shortId) {
        return ResponseEntity.ok(studentService.getStudentAttendances(shortId));
    }

    @PostMapping("/validate-next")
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Le recueil est terminé",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Élève introuvable",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<VerseDto> validateNextVerse(@PathVariable String shortId) {
        return ResponseEntity.ok(studentService.validateNextVerse(shortId));
    }

    @PostMapping("/attendances")
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Requête invalide",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Élève ou séance introuvable",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Présence déjà enregistrée pour cette séance",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<AttendanceDto> addAttendance(
            @PathVariable String shortId,
            @Valid @RequestBody AttendanceRequest request) {
        return ResponseEntity.ok(studentService.addAttendance(shortId, request));
    }
}
