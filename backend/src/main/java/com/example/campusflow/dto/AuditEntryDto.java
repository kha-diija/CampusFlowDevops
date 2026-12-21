package com.example.campusflow.dto;

import java.time.LocalDateTime;

public record AuditEntryDto(
    Long id,
    String categorie,
    String action,
    String ancienneValeur,
    String nouvelleValeur,
    LocalDateTime dateAction,
    Long utilisateurId,
    String utilisateur,
    String utilisateurEmail
) {}
