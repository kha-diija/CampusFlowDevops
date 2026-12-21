package com.example.campusflow.dto;

import com.example.campusflow.enums.Role;
import java.util.List;

public record ProfilResponse(
    Long id,
    String nom,
    String prenom,
    String email,
    Role role,
    Boolean actif,
    String matricule,
    String cne,
    Boolean responsableClasse,
    List<ClasseOptionDto> classes
) {}
