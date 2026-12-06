package com.example.campusflow.dto;

import com.example.campusflow.enums.Role;

public record UserResponse(Long id, String nom, String prenom, String email, Role role, Boolean actif) {}
