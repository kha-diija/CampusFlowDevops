package com.example.campusflow.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record SalleRequest(
    @NotBlank String nom,
    @NotNull @Min(1) Integer capacite,
    String localisation,
    @NotNull Boolean disponible,
    List<Long> equipementIds
) {}
