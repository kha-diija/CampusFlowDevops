package com.example.campusflow.dto;

import com.example.campusflow.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * responsableClasse = true  -> responsable de classe (classeIds obligatoire)
 * responsableClasse = false -> responsable de club   (clubNom obligatoire)
 */
public record CreateUserRequest(
    @NotBlank String nom,
    @NotBlank String prenom,
    @NotBlank @Email String email,
    @NotBlank @Size(min = 8, max = 255) String password,
    @NotNull Role role,
    String matricule,
    String cne,
    Boolean responsableClasse,
    List<Long> classeIds,
    String clubNom
) {
    public CreateUserRequest(String nom, String prenom, String email, String password, Role role,
                             String matricule, String cne, Boolean responsableClasse) {
        this(nom, prenom, email, password, role, matricule, cne, responsableClasse, null, null);
    }

    public CreateUserRequest(String nom, String prenom, String email, String password, Role role,
                             String matricule, String cne, Boolean responsableClasse, List<Long> classeIds) {
        this(nom, prenom, email, password, role, matricule, cne, responsableClasse, classeIds, null);
    }
}
