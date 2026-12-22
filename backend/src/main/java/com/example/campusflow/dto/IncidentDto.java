package com.example.campusflow.dto;

import com.example.campusflow.enums.StatutIncident;
import java.time.LocalDateTime;
import java.util.List;

public record IncidentDto(Long id, String description, LocalDateTime dateSignalement, StatutIncident statut,
                          boolean bloquant, Long utilisateurId, String declarant, Long salleId, String salleNom,
                          List<ReservationImpactDto> reservationsAssociees) {
}
