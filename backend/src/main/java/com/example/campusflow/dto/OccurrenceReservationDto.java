package com.example.campusflow.dto;

import com.example.campusflow.enums.StatutReservation;
import java.time.LocalDate;
import java.time.LocalTime;

public record OccurrenceReservationDto(Long id, LocalDate date, LocalTime heureDebut, LocalTime heureFin,
                                       StatutReservation statut) {
}
