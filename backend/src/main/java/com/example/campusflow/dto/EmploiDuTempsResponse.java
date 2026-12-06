package com.example.campusflow.dto;

import java.time.LocalDateTime;

public record EmploiDuTempsResponse(
    Long id,
    Long anneeUniversitaireId,
    String anneeUniversitaire,
    Integer version,
    LocalDateTime dateImportation,
    int nombreCours
) {}
