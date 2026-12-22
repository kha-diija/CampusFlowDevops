package com.example.campusflow.dto;

public record DashboardDto(long reservationsEnAttente, long reservationsAcceptees, long reservationsRefusees,
                           long reservationsAnnulees) {
}
