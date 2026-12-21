package com.example.campusflow.controller;

import com.example.campusflow.dto.IncidentDto;
import com.example.campusflow.dto.IncidentHistoryDto;
import com.example.campusflow.dto.IncidentStatusRequest;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.enums.StatutIncident;
import com.example.campusflow.repository.UtilisateurRepository;
import com.example.campusflow.service.IncidentService;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/admin/incidents")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminIncidentController {
    private final IncidentService incidentService;
    private final UtilisateurRepository utilisateurRepository;

    @GetMapping
    public List<IncidentDto> lister(
            @RequestParam(required = false) StatutIncident statut,
            @RequestParam(required = false) Long salleId,
            @RequestParam(required = false) Long utilisateurId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au,
            @RequestParam(required = false) String q) {
        return incidentService.administrer(statut, salleId, utilisateurId, du, au, q);
    }

    @GetMapping("/stats")
    public IncidentService.IncidentStats stats() {
        return incidentService.statistiques();
    }

    @GetMapping("/{id}")
    public IncidentDto detail(@PathVariable Long id) {
        Utilisateur admin = utilisateur();
        return incidentService.detail(id, admin, true);
    }

    @PatchMapping("/{id}/statut")
    public IncidentDto changerStatut(@PathVariable Long id, @RequestBody IncidentStatusRequest request,
                                     Authentication authentication) {
        return incidentService.changerStatut(id, request, utilisateur(authentication));
    }

    @PostMapping("/{id}/lever-blocage")
    public IncidentDto leverBlocage(@PathVariable Long id, Authentication authentication) {
        return incidentService.leverBlocage(id, utilisateur(authentication));
    }

    @GetMapping("/{id}/historique")
    public List<IncidentHistoryDto> historique(@PathVariable Long id, Authentication authentication) {
        return incidentService.historique(id, utilisateur(authentication));
    }

    private Utilisateur utilisateur() {
        return utilisateurRepository.findByEmail(org.springframework.security.core.context.SecurityContextHolder
                        .getContext().getAuthentication().getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
    }

    private Utilisateur utilisateur(Authentication authentication) {
        return utilisateurRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
    }
}
