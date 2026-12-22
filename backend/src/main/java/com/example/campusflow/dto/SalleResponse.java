package com.example.campusflow.dto;

import java.util.List;

public record SalleResponse(
    Long id,
    String nom,
    Integer capacite,
    String localisation,
    Boolean disponible,
    Boolean administrativelyAvailable,
    List<EquipementResponse> equipements
) {}
