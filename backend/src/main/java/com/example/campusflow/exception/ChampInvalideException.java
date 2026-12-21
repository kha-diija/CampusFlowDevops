package com.example.campusflow.exception;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Erreur métier rattachée à un champ de formulaire précis (affichée sous le champ côté client). */
public class ChampInvalideException extends ResponseStatusException {

    private final String champ;

    public ChampInvalideException(HttpStatus status, String champ, String message) {
        super(status, message);
        this.champ = champ;
    }

    public String getChamp() {
        return champ;
    }

    public Map<String, String> fieldErrors() {
        return Map.of(champ, getReason());
    }
}
