package com.example.campusflow.service;

import com.example.campusflow.dto.NotificationDto;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Notifications temps réel (Server-Sent Events). Chaque utilisateur peut avoir plusieurs
 * connexions ouvertes (plusieurs onglets) ; toutes reçoivent les nouvelles notifications.
 */
@Slf4j
@Service
public class NotificationStreamService {

    private static final long TIMEOUT_MS = 30 * 60 * 1000L; // le navigateur se reconnecte automatiquement

    private final Map<Long, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long utilisateurId) {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);
        emitters.computeIfAbsent(utilisateurId, id -> new CopyOnWriteArrayList<>()).add(emitter);
        Runnable retirer = () -> retirer(utilisateurId, emitter);
        emitter.onCompletion(retirer);
        emitter.onTimeout(retirer);
        emitter.onError(error -> retirer.run());
        try {
            emitter.send(SseEmitter.event().name("connected").data("ok"));
        } catch (IOException exception) {
            retirer.run();
        }
        return emitter;
    }

    public void push(Long utilisateurId, NotificationDto notification) {
        List<SseEmitter> connexions = emitters.get(utilisateurId);
        if (connexions == null) {
            return;
        }
        for (SseEmitter emitter : connexions) {
            try {
                emitter.send(SseEmitter.event().name("notification")
                    .data(notification, MediaType.APPLICATION_JSON));
            } catch (IOException | IllegalStateException exception) {
                retirer(utilisateurId, emitter);
            }
        }
    }

    /** Évite que nginx / un proxy ne coupe les connexions inactives. */
    @Scheduled(fixedRate = 25_000)
    public void heartbeat() {
        emitters.forEach((utilisateurId, connexions) -> {
            for (SseEmitter emitter : connexions) {
                try {
                    emitter.send(SseEmitter.event().comment("ping"));
                } catch (IOException | IllegalStateException exception) {
                    retirer(utilisateurId, emitter);
                }
            }
        });
    }

    private void retirer(Long utilisateurId, SseEmitter emitter) {
        List<SseEmitter> connexions = emitters.get(utilisateurId);
        if (connexions != null) {
            connexions.remove(emitter);
            if (connexions.isEmpty()) {
                emitters.remove(utilisateurId, connexions);
            }
        }
    }
}
