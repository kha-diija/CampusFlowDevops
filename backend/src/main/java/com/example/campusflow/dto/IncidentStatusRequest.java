package com.example.campusflow.dto;

import com.example.campusflow.enums.StatutIncident;

public record IncidentStatusRequest(StatutIncident statut, Boolean bloquant) {
}
