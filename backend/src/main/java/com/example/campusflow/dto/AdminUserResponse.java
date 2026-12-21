package com.example.campusflow.dto;

import com.example.campusflow.enums.Role;
import java.util.List;

public record AdminUserResponse(
    Long id,
    String nom,
    String prenom,
    String email,
    Role role,
    Boolean actif,
    String matricule,
    String cne,
    Boolean responsableClasse,
    List<ClasseOptionDto> classes,
    String clubNom
) {
    public AdminUserResponse(Long id, String nom, String prenom, String email, Role role, Boolean actif,
                             String matricule, String cne, Boolean responsableClasse) {
        this(id, nom, prenom, email, role, actif, matricule, cne, responsableClasse, List.of(), null);
    }

    public AdminUserResponse(Long id, String nom, String prenom, String email, Role role, Boolean actif,
                             String matricule, String cne, Boolean responsableClasse,
                             List<ClasseOptionDto> classes) {
        this(id, nom, prenom, email, role, actif, matricule, cne, responsableClasse, classes, null);
    }
}
