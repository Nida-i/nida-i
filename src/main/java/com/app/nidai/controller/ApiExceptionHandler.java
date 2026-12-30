package com.app.nidai.controller;

import java.util.Comparator;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.app.nidai.exception.BusinessException;
import com.app.nidai.exception.BusinessRuleException;
import com.app.nidai.exception.ConflictException;
import com.app.nidai.exception.NotFoundException;

import io.swagger.v3.oas.annotations.Hidden;

/**
 * Traduit toutes les erreurs de l'API au format RFC 9457 (application/problem+json).
 * La classe parente couvre déjà les erreurs de Spring MVC : JSON illisible, méthode non autorisée...
 */
@Hidden // les réponses d'erreur sont documentées route par route
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ApiExceptionHandler.class);
    private static final String CODE = "code";

    /** Un champ refusé dans le corps de la requête. */
    public record InvalidField(String field, String message) {}

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException exception) {
        return toProblem(HttpStatus.NOT_FOUND, exception);
    }

    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException exception) {
        return toProblem(HttpStatus.CONFLICT, exception);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ProblemDetail handleBusinessRule(BusinessRuleException exception) {
        return toProblem(HttpStatus.BAD_REQUEST, exception);
    }

    /** Erreur imprévue : le détail va dans les journaux, jamais dans la réponse. */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception exception) {
        LOGGER.error("Erreur imprévue", exception);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur imprévue est survenue.");
        problem.setProperty(CODE, "INTERNAL_ERROR");
        return problem;
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<InvalidField> errors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new InvalidField(error.getField(), error.getDefaultMessage()))
                .sorted(Comparator.comparing(InvalidField::field))
                .toList();
        ProblemDetail problem = exception.getBody();
        problem.setDetail("La requête contient des champs invalides.");
        problem.setProperty(CODE, "VALIDATION_FAILED");
        problem.setProperty("errors", errors);
        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    private static ProblemDetail toProblem(HttpStatus status, BusinessException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, exception.getMessage());
        problem.setProperty(CODE, exception.getCode());
        return problem;
    }
}
