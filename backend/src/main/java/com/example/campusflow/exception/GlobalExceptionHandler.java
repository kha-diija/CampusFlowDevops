package com.example.campusflow.exception;

import com.example.campusflow.dto.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ChampInvalideException.class)
    public ResponseEntity<ApiError> handleChamp(ChampInvalideException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
        return build(status, exception.getReason(), request, exception.fieldErrors());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> handleStatus(ResponseStatusException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
        return build(status, exception.getReason(), request, null);
    }

    /** Un message par champ invalide, en français, pour l'afficher sous chaque champ du formulaire. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException exception, HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors()
            .forEach(error -> fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        String message = fieldErrors.size() == 1
            ? fieldErrors.values().iterator().next()
            : "Certains champs sont invalides. Corrigez-les puis réessayez.";
        return build(HttpStatus.BAD_REQUEST, message, request, fieldErrors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadable(HttpMessageNotReadableException exception, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST,
            "Les données envoyées sont illisibles ou une valeur n'est pas autorisée. Vérifiez le formulaire.", request, null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleIntegrity(DataIntegrityViolationException exception, HttpServletRequest request) {
        log.warn("Violation d'intégrité : {}", exception.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT,
            "Cette valeur existe déjà (e-mail, CNE ou matricule) ou une donnée liée est encore utilisée.", request, null);
    }

    @ExceptionHandler({BadCredentialsException.class, AuthenticationException.class, DisabledException.class})
    public ResponseEntity<ApiError> handleAuthentication(Exception exception, HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, "E-mail ou mot de passe incorrect", request, null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleDenied(AccessDeniedException exception, HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, "Accès refusé", request, null);
    }

    /** Filet de sécurité : jamais de trace technique renvoyée au client. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception exception, HttpServletRequest request) {
        if (exception instanceof ErrorResponse errorResponse) { // 404, 405, 415, paramètre invalide…
            HttpStatus status = HttpStatus.valueOf(errorResponse.getStatusCode().value());
            return build(status, messagePourStatut(status), request, null);
        }
        log.error("Erreur inattendue sur {}", request.getRequestURI(), exception);
        return build(HttpStatus.INTERNAL_SERVER_ERROR,
            "Une erreur interne est survenue. Réessayez plus tard ou contactez l'administrateur.", request, null);
    }

    private String messagePourStatut(HttpStatus status) {
        return switch (status) {
            case NOT_FOUND -> "Ressource introuvable.";
            case METHOD_NOT_ALLOWED -> "Action non autorisée sur cette ressource.";
            case UNSUPPORTED_MEDIA_TYPE -> "Format de données non pris en charge.";
            default -> "Requête invalide.";
        };
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String message, HttpServletRequest request,
                                           Map<String, String> fieldErrors) {
        ApiError body = new ApiError(Instant.now(), status.value(), status.getReasonPhrase(), message,
            request.getRequestURI(), fieldErrors);
        return ResponseEntity.status(status).body(body);
    }
}
