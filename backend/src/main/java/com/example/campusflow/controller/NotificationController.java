package com.example.campusflow.controller;

import com.example.campusflow.dto.NotificationCountDto;
import com.example.campusflow.dto.NotificationDto;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.repository.UtilisateurRepository;
import com.example.campusflow.service.NotificationService;
import com.example.campusflow.service.NotificationStreamService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationStreamService streamService;
    private final UtilisateurRepository utilisateurRepository;

    @GetMapping
    public List<NotificationDto> lister(Authentication authentication) {
        return notificationService.lister(utilisateur(authentication).getId());
    }

    /** Flux temps réel (SSE) : une nouvelle notification est poussée dès sa création. */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(Authentication authentication) {
        return streamService.subscribe(utilisateur(authentication).getId());
    }

    @GetMapping("/non-lues")
    public NotificationCountDto nonLues(Authentication authentication) {
        return new NotificationCountDto(notificationService.compterNonLues(utilisateur(authentication).getId()));
    }

    @PatchMapping("/{id}/lu")
    public NotificationDto marquerLue(@PathVariable Long id, Authentication authentication) {
        return notificationService.marquerLue(id, utilisateur(authentication));
    }

    @PatchMapping("/tout-lu")
    public void marquerToutesLues(Authentication authentication) {
        notificationService.marquerToutesLues(utilisateur(authentication));
    }

    private Utilisateur utilisateur(Authentication authentication) {
        return utilisateurRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
    }
}
