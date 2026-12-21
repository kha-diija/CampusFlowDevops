package com.example.campusflow.dto;

import com.example.campusflow.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * responsableClasse = true  -> responsable de classe (classeIds obligatoire, 2 responsables maximum par classe)
 * responsableClasse = false -> responsable de club   (clubNom obligatoire)
 */
public record CreateUserRequest(
    @NotBlank(message = "Le nom est obligatoire.") String nom,
    @NotBlank(message = "Le prénom est obligatoire.") String prenom,
    @NotBlank(message = "L'adresse e-mail est obligatoire.")
    @Email(message = "L'adresse e-mail n'est pas valide (exemple : nom@campusflow.ma).") String email,
    @NotBlank(message = "Le mot de passe est obligatoire.")
    @Size(min = 8, max = 255, message = "Le mot de passe doit contenir au moins 8 caractères.") String password,
    @NotNull(message = "Le rôle est obligatoire.") Role role,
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
