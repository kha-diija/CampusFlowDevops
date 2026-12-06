package com.example.campusflow.dto;

import java.time.LocalTime;

public record CoursProgrammeResponse(
    Long id,
    String jour,
    LocalTime heureDebut,
    LocalTime heureFin,
    String matiere,
    String salle,
    String enseignant,
    String classe
) {}
