package com.example.campusflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record UpdateUserRequest(
    @NotBlank(message = "Le nom est obligatoire.") String nom,
    @NotBlank(message = "Le prénom est obligatoire.") String prenom,
    @NotBlank(message = "L'adresse e-mail est obligatoire.")
    @Email(message = "L'adresse e-mail n'est pas valide (exemple : nom@campusflow.ma).") String email,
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
