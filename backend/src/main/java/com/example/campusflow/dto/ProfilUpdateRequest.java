package com.example.campusflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProfilUpdateRequest(
    @NotBlank @Size(max = 120) String nom,
    @NotBlank @Size(max = 120) String prenom,
    @NotBlank @Email @Size(max = 190) String email
) {}
