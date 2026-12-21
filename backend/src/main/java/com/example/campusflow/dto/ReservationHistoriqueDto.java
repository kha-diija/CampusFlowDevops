package com.example.campusflow.dto;

import java.time.LocalDateTime;

public record ReservationHistoriqueDto(Long id, String action, String ancienneValeur, String nouvelleValeur,
                                       LocalDateTime dateAction, Long utilisateurId, String utilisateur) {
}
