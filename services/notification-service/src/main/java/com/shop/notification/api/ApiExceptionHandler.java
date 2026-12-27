package com.shop.notification.api;

import com.shop.notification.application.NotFoundException;
import com.shop.notification.domain.BusinessRuleException;
import com.shop.notification.domain.FailedMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.HashMap;
import java.util.Map;

/**
 * Turns exceptions into clear error answers (the "Problem Details" format).
 * The parent class already handles common web errors, such as invalid JSON.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(BusinessRuleException.class)
    public ProblemDetail handleBusinessRule(BusinessRuleException exception) {
        return problem(HttpStatus.CONFLICT, exception.getCode(), exception.getMessage());
    }

    /** Two admins clicked at the same moment. The database accepted only the first one. */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleSameTimeChange(OptimisticLockingFailureException exception) {
        if (exception instanceof ObjectOptimisticLockingFailureException failure
                && FailedMessage.class.getName().equals(failure.getPersistentClassName())) {
            return problem(HttpStatus.CONFLICT, "ALREADY_DONE", "Somebody already took care of this message.");
        }
        return problem(HttpStatus.CONFLICT, "ALREADY_ANSWERED", "This question already has an answer.");
    }

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "NOT_FOUND", exception.getMessage());
    }

    /** The mail server does not answer. */
    @ExceptionHandler(MailException.class)
    public ProblemDetail handleMailProblem(MailException exception) {
        log.error("The email was not sent", exception);
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "EMAIL_NOT_SENT", "We cannot send emails now.");
    }

    /** Never show internal details to the caller. They go to the log only. */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception exception) {
        log.error("Unexpected error", exception);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Something went wrong. Please try again.");
    }

    /** Adds the name of each wrong field, so the screen can show the message next to it. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new HashMap<>();
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            errors.put(error.getField(), error.getDefaultMessage());
        }
        return validationFailed(errors);
    }

    /** Spring uses this exception instead when the method also checks a header or a page number. */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new HashMap<>();
        for (ParameterValidationResult result : exception.getParameterValidationResults()) {
            if (result instanceof ParameterErrors body) {
                for (FieldError error : body.getFieldErrors()) {
                    errors.put(error.getField(), error.getDefaultMessage());
                }
            } else {
                String name = result.getMethodParameter().getParameterName();
                errors.put(name, result.getResolvableErrors().get(0).getDefaultMessage());
            }
        }
        return validationFailed(errors);
    }

    private ResponseEntity<Object> validationFailed(Map<String, String> errors) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Some fields are not valid.");
        problem.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(problem);
    }

    private ProblemDetail problem(HttpStatus status, String code, String message) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, message);
        problem.setProperty("code", code);
        return problem;
    }
}
