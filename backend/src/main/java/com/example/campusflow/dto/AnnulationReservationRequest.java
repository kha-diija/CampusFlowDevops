package com.example.campusflow.dto;

public record AnnulationReservationRequest(
    Long occurrenceId,
    String portee
) {}
