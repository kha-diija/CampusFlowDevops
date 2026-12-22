package com.example.campusflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record UpdateUserRequest(
    @NotBlank String nom,
    @NotBlank String prenom,
    @NotBlank @Email String email,
    Boolean actif,
    String matricule,
    String cne,
    Boolean responsableClasse,
    List<Long> classeIds,
    Boolean isClassRepresentative,
    Boolean isClubPresident,
    List<Long> clubIds
) {
    public UpdateUserRequest(String nom, String prenom, String email, Boolean actif,
                             String matricule, String cne, Boolean responsableClasse) {
        this(nom, prenom, email, actif, matricule, cne, responsableClasse, null,
            responsableClasse, null, null);
    }
}
