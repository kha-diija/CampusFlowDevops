package com.example.campusflow.dto;

import com.example.campusflow.enums.Role;

public record AdminUserResponse(
    Long id,
    String nom,
    String prenom,
    String email,
    Role role,
    Boolean actif,
    String matricule,
    String cne,
    Boolean responsableClasse
) {}
