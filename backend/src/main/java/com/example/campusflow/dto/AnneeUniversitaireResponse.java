package com.example.campusflow.dto;

import java.time.LocalDate;

public record AnneeUniversitaireResponse(
    Long id,
    String libelle,
    LocalDate dateDebut,
    LocalDate dateFin
) {}
