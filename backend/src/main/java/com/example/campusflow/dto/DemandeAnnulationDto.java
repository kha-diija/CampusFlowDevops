package com.example.campusflow.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record DemandeAnnulationDto(
    Long demandeId,
    ReservationDto reservation,
    Long occurrenceId,
    LocalDate occurrenceDate,
    LocalTime occurrenceDebut,
    LocalTime occurrenceFin,
    String portee,
    String motif,
    String demandeur
) {}
