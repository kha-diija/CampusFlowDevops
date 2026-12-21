package com.example.campusflow.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.example.campusflow.dto.ApiError;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/admin/users");

    @Test
    void uneErreurDeChampContientLeNomDuChamp() {
        ResponseEntity<ApiError> response = handler.handleChamp(
                new ChampInvalideException(HttpStatus.CONFLICT, "email", "Cette adresse e-mail est déjà utilisée."), request);

        assertEquals(409, response.getStatusCode().value());
        assertEquals("Cette adresse e-mail est déjà utilisée.", response.getBody().message());
        assertEquals("Cette adresse e-mail est déjà utilisée.", response.getBody().fieldErrors().get("email"));
    }

    @Test
    void uneViolationDeContrainteRenvoieUnMessageLisibleSansTraceTechnique() {
        ResponseEntity<ApiError> response = handler.handleIntegrity(
                new DataIntegrityViolationException("duplicate key value violates unique constraint uk_cne"), request);

        assertEquals(409, response.getStatusCode().value());
        assertNull(response.getBody().fieldErrors());
        assertEquals(false, response.getBody().message().contains("uk_cne"));
    }

    @Test
    void uneErreurInattendueRenvoieUn500Generique() {
        ResponseEntity<ApiError> response = handler.handleUnexpected(new IllegalStateException("secret interne"), request);

        assertEquals(500, response.getStatusCode().value());
        assertEquals(false, response.getBody().message().contains("secret interne"));
    }
}
