package com.example.campusflow.dto;

import com.example.campusflow.enums.StatutReservation;
import com.example.campusflow.enums.TypeActivite;
import com.example.campusflow.enums.TypeReservation;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public record ReservationDto(
        Long id,
        String reference,
        String motif,
        Integer nombreParticipants,
        LocalDateTime dateCreation,
        StatutReservation statut,
        TypeActivite typeActivite,
        TypeReservation typeReservation,
        String motifRefus,
        Long utilisateurId,
        String demandeur,
        Long salleId,
        String salleNom,
        LocalDate date,
        LocalDate dateDebut,
        LocalDate dateFin,
        LocalTime heureDebut,
        LocalTime heureFin,
        String frequence,
        List<String> jours,
        Long clubId,
        String clubNom,
        List<Long> equipementIds,
        List<Long> classeIds,
        List<OccurrenceReservationDto> occurrences) {
}
