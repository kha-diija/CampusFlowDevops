package com.example.campusflow.dto;

import java.util.List;

public record SalleDto(Long id, String nom, String batiment, Integer capacite, String type,
                       String equipements, Boolean disponible) {
}
