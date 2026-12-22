package com.example.campusflow.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record AffectationAnnuelleRequest(Long salleId, Long clubId, Long anneeUniversitaireId,
                                         String jourSemaine, LocalDate dateDebut, LocalDate dateFin,
                                         LocalTime heureDebut, LocalTime heureFin) {
}
