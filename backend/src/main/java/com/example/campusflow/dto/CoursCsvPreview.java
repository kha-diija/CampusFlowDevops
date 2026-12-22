package com.example.campusflow.dto;

public record CoursCsvPreview(
    int line,
    String classe,
    String enseignant,
    String matiere,
    String salle,
    String jour,
    String heureDebut,
    String heureFin
) {}
