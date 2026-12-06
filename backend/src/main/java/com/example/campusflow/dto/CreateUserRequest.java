package com.example.campusflow.dto;

import com.example.campusflow.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
    @NotBlank String nom,
    @NotBlank String prenom,
    @NotBlank @Email String email,
    @NotBlank @Size(min = 8, max = 255) String password,
    @NotNull Role role,
    String matricule,
    String cne,
    Boolean responsableClasse
) {}
