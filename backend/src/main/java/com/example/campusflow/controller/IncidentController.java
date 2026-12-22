package com.example.campusflow.controller;

import com.example.campusflow.dto.IncidentDto;
import com.example.campusflow.dto.IncidentRequest;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.enums.Role;
import com.example.campusflow.repository.UtilisateurRepository;
import com.example.campusflow.service.IncidentService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/incidents")
@RequiredArgsConstructor
public class IncidentController {
    private final IncidentService incidentService;
    private final UtilisateurRepository utilisateurRepository;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IncidentDto signaler(@RequestBody IncidentRequest request, Authentication authentication) {
        return incidentService.signaler(request, currentUser(authentication));
    }

    @GetMapping("/mes")
    public List<IncidentDto> mes(Authentication authentication) {
        return incidentService.mes(currentUser(authentication));
    }

    @GetMapping("/{id}")
    public IncidentDto detail(@PathVariable Long id, Authentication authentication) {
        Utilisateur user = currentUser(authentication);
        return incidentService.detail(id, user, user.getRole() == Role.ADMIN);
    }

    private Utilisateur currentUser(Authentication authentication) {
        return utilisateurRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
    }
}
