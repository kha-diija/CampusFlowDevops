package com.example.campusflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.repository.NotificationRepository;
import com.example.campusflow.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock NotificationRepository notificationRepository;
    @Mock UtilisateurRepository utilisateurRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks NotificationService service;

    @Test
    void neRecreePasUneNotificationDejaEmisePourLeMemeEvenement() {
        Etudiant etudiant = new Etudiant();
        etudiant.setId(42L);
        etudiant.setActif(true);
        when(notificationRepository.existsByUtilisateurIdAndCodeEvenement(42L, "RESERVATION_ACCEPTEE:1:USER:42"))
            .thenReturn(true);

        service.notifier(etudiant, "Titre", "Contenu", "RESERVATION_ACCEPTEE", "RESERVATION", 1L,
            "RESERVATION_ACCEPTEE:1:USER:42");

        verify(notificationRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void persistePuisPublieUnEvenementApresCreation() {
        Etudiant etudiant = new Etudiant();
        etudiant.setId(42L);
        etudiant.setActif(true);
        when(notificationRepository.save(any())).thenAnswer(invocation -> {
            com.example.campusflow.entity.Notification notification = invocation.getArgument(0);
            notification.setId(9L);
            return notification;
        });

        service.notifier(etudiant, "Titre", "Contenu", "RESERVATION_ACCEPTEE", "RESERVATION", 1L,
            "RESERVATION_ACCEPTEE:1:USER:42");

        ArgumentCaptor<NotificationCreatedEvent> event = ArgumentCaptor.forClass(NotificationCreatedEvent.class);
        verify(eventPublisher).publishEvent(event.capture());
        assertEquals(9L, event.getValue().notification().id());
        assertEquals(42L, event.getValue().utilisateurId());
    }
}
