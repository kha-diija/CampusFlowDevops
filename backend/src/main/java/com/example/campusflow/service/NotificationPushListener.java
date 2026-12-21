package com.example.campusflow.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Pousse la notification vers le navigateur uniquement une fois la transaction validée. */
@Component
@RequiredArgsConstructor
public class NotificationPushListener {

    private final NotificationStreamService streamService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onNotificationCreated(NotificationCreatedEvent event) {
        streamService.push(event.utilisateurId(), event.notification());
    }
}
