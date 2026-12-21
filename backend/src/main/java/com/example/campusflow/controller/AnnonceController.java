package com.example.campusflow.controller;

import com.example.campusflow.dto.AnnonceDto;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.repository.UtilisateurRepository;
import com.example.campusflow.service.AnnonceService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/annonces")
@RequiredArgsConstructor
public class AnnonceController {

    private final AnnonceService annonceService;
    private final UtilisateurRepository utilisateurRepository;

    @GetMapping
    public List<AnnonceDto> lister(@RequestParam(required = false) String q, Authentication authentication) {
        return annonceService.listerPubliees(utilisateur(authentication), q);
    }

    private Utilisateur utilisateur(Authentication authentication) {
        return utilisateurRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
    }
}
