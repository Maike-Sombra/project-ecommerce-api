package com.umbrastack.ecommerce.controllers.exceptions;

import com.umbrastack.ecommerce.services.exceptions.DatabaseException;
import com.umbrastack.ecommerce.services.exceptions.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;

import java.net.URI;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@ControllerAdvice
public class ResourceExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleResourceNotFound(ResourceNotFoundException e, WebRequest request){
        HttpStatus status = HttpStatus.NOT_FOUND;//404
        //estrtura padrão RFC 7807
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, e.getMessage());

        problemDetail.setTitle("Resource Not Found");
        problemDetail.setType(URI.create("https://umbrastack.com/errors/not-found"));

        problemDetail.setProperty("timestamp", Instant.now());
        problemDetail.setProperty("path", request.getDescription(false).replace("uri=", ""));

        return problemDetail;
    }
    // erro de banco de dados (delete)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException e, WebRequest request){
        HttpStatus status = HttpStatus.CONFLICT; //409 conflict

        String message = "Não é possível realizar esta operação pois o registro possui dados vinculados em outras partes do sistema.";
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, message);

        problemDetail.setTitle("Database Integrity Violation");
        problemDetail.setType(URI.create("https://umbrastack.com/errors/database-conflict"));

        problemDetail.setProperty("timestamp", Instant.now());
        problemDetail.setProperty("path", request.getDescription(false).replace("uri=", ""));

        return problemDetail;
    }
    // erro de validação (post/put)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidationExceptions(MethodArgumentNotValidException e, WebRequest request){
        HttpStatus status = HttpStatus.UNPROCESSABLE_CONTENT; //422 unprocessable content
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, "A Validação de um ou mais campos falhou.");

        problemDetail.setTitle("Validation Error");
        problemDetail.setType(URI.create("https://umbrastack.com/errors/validation-failed"));

        problemDetail.setProperty("timestamp", Instant.now());
        problemDetail.setProperty("path", request.getDescription(false).replace("uri=", ""));

        Map<String, String> fieldErrors = new HashMap<>();
        for (FieldError fieldError : e.getBindingResult().getFieldErrors()){
            fieldErrors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        problemDetail.setProperty("errors", fieldErrors);

        return problemDetail;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGeneralException(Exception e, WebRequest request) {
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR; // Status 500

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                status,
                "Ocorreu um erro interno inesperado no servidor. Por favor, tente novamente mais tarde."
        );

        problemDetail.setTitle("Internal Server Error");
        problemDetail.setProperty("timestamp", Instant.now());
        problemDetail.setProperty("path", request.getDescription(false).replace("uri=", ""));
        
        // IMPORTANTE: Faça o log do erro real no terminal/arquivo para você conseguir debugar depois!
        // logger.error("Erro não esperado: ", e);

        return problemDetail;
    }
    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthenticationException(AuthenticationException e, WebRequest request) {
        HttpStatus status = HttpStatus.UNAUTHORIZED; // 401
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                status,
                "Credenciais inválidas. Verifique seu e-mail e senha."
        );
        problemDetail.setTitle("Authentication Error");
        problemDetail.setProperty("timestamp", Instant.now());
        problemDetail.setProperty("path", request.getDescription(false).replace("uri=", ""));

        return problemDetail;
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ProblemDetail handlePropertyReference(PropertyReferenceException e, WebRequest request) {
        HttpStatus status = HttpStatus.BAD_REQUEST; // 400 Bad Request

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                status,
                "Parâmetro de ordenação inválido: '" + e.getPropertyName() + "'."
        );

        problemDetail.setTitle("Invalid Sort Parameter");
        problemDetail.setType(URI.create("https://umbrastack.com"));
        problemDetail.setProperty("timestamp", Instant.now());
        problemDetail.setProperty("path", request.getDescription(false).replace("uri=", ""));

        return problemDetail;
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException e, WebRequest request) {
        HttpStatus status = HttpStatus.FORBIDDEN;

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, e.getMessage());
        problemDetail.setTitle("Access Denied");
        problemDetail.setType(URI.create("https://umbrastack.com"));

        problemDetail.setProperty("timestamp", Instant.now());
        problemDetail.setProperty("path", request.getDescription(false).replace("uri=", ""));

        return problemDetail;
    }

    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail handleIllegalState(IllegalStateException e, WebRequest request) {
        HttpStatus status = HttpStatus.BAD_REQUEST; // 400 Bad Request

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, e.getMessage());
        problemDetail.setTitle("Invalid Operation State");
        problemDetail.setType(URI.create("https://umbrastack.com/errors/invalid-state"));
        problemDetail.setProperty("timestamp", Instant.now());
        problemDetail.setProperty("path", request.getDescription(false).replace("uri=", ""));

        return problemDetail;
    }
}
