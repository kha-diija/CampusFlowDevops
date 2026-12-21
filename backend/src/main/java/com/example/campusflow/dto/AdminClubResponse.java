package com.example.campusflow.dto;

import java.time.LocalDateTime;
import java.util.List;

public record AdminClubResponse(
    Long id, String nom, String description, String email, Boolean actif,
    Long presidentId, String presidentNom, List<PresidentHistory> historiquePresidents
) {
    public record PresidentHistory(Long ancienPresidentId, String ancienPresidentNom,
                                   Long nouveauPresidentId, String nouveauPresidentNom,
                                   LocalDateTime dateChangement) { }
}