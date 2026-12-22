package com.example.campusflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AdminClubRequest(
    @NotBlank String nom,
    String description,
    @Email String email,
    Boolean actif,
    Long presidentId
) { }