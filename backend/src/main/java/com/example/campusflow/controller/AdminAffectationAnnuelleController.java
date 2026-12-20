package com.example.campusflow.controller;

import com.example.campusflow.dto.AffectationAnnuelleDto;
import com.example.campusflow.dto.AffectationAnnuelleRequest;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.repository.UtilisateurRepository;
import com.example.campusflow.service.AffectationAnnuelleService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/admin/affectations-annuelles")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminAffectationAnnuelleController {
    private final AffectationAnnuelleService service;
    private final UtilisateurRepository utilisateurRepository;

    @GetMapping
    public List<AffectationAnnuelleDto> lister() {
        return service.lister();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AffectationAnnuelleDto creer(@RequestBody AffectationAnnuelleRequest request, Authentication authentication) {
        Utilisateur admin = utilisateurRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
        return service.creer(request, admin);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id, Authentication authentication) {
        Utilisateur admin = utilisateurRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
        service.supprimer(id, admin);
    }
}
