package com.example.campusflow.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record AffectationAnnuelleDto(Long id, Long salleId, String salleNom, Long clubId, String clubNom,
                                     Long anneeUniversitaireId, String anneeUniversitaire,
                                     String jourSemaine, LocalDate dateDebut, LocalDate dateFin,
                                     LocalTime heureDebut, LocalTime heureFin) {
}
