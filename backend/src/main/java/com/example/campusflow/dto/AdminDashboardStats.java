package com.example.campusflow.dto;

public record AdminDashboardStats(
    long totalUtilisateurs,
    long administrateurs,
    long enseignants,
    long etudiants,
    long totalSalles,
    long sallesDisponibles,
    long reservationsEnAttente,
    long reservationsAcceptees,
    long incidentsNonResolus
) {}
