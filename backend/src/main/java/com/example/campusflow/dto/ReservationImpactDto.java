package com.example.campusflow.dto;

import com.example.campusflow.enums.StatutReservation;
import java.time.LocalDate;
import java.time.LocalTime;

public record ReservationImpactDto(Long id, String reference, StatutReservation statut, String demandeur,
                                   LocalDate date, LocalTime heureDebut, LocalTime heureFin) {
}
