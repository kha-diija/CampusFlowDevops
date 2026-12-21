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
    String clubNom
) {
    public UpdateUserRequest(String nom, String prenom, String email, Boolean actif,
                             String matricule, String cne, Boolean responsableClasse) {
        this(nom, prenom, email, actif, matricule, cne, responsableClasse, null, null);
    }

    public UpdateUserRequest(String nom, String prenom, String email, Boolean actif,
                             String matricule, String cne, Boolean responsableClasse, List<Long> classeIds) {
        this(nom, prenom, email, actif, matricule, cne, responsableClasse, classeIds, null);
    }
}
