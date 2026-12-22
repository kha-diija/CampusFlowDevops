package com.example.campusflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ImportEmploiDuTempsRequest(
    @NotNull Long anneeUniversitaireId,
    @NotBlank String csvContent
) {}
