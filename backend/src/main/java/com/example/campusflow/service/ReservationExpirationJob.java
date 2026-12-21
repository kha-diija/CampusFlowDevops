package com.example.campusflow.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReservationExpirationJob {

    private final ReservationService reservationService;

    @Scheduled(cron = "0 5 * * * *")
    public void expirerReservationsTerminees() {
        reservationService.expirerReservationsTerminees();
    }
}
