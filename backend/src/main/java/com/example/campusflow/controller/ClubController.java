package com.example.campusflow.controller;

import com.example.campusflow.repository.ClubAssociationRepository;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.repository.UtilisateurRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/clubs")
@RequiredArgsConstructor
public class ClubController {
    private final ClubAssociationRepository repository;
    private final UtilisateurRepository utilisateurRepository;

    @GetMapping
    public List<ClubResponse> lister(Authentication authentication) {
        Utilisateur user = utilisateurRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
        if (!(user instanceof com.example.campusflow.entity.Etudiant)) return List.of();
        return repository.findByPresidentIdAndActifTrue(user.getId()).stream()
                .map(club -> new ClubResponse(club.getId(), club.getNom())).toList();
    }

    public record ClubResponse(Long id, String nom) { }
}
