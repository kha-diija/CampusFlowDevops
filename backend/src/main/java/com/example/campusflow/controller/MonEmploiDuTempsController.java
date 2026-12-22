package com.example.campusflow.controller;

import com.example.campusflow.dto.CoursProgrammeResponse;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.repository.UtilisateurRepository;
import com.example.campusflow.service.EmploiDuTempsService;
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
@RequestMapping("/emplois-du-temps")
@RequiredArgsConstructor
public class MonEmploiDuTempsController {

    private final EmploiDuTempsService emploiDuTempsService;
    private final UtilisateurRepository utilisateurRepository;

    @GetMapping("/mes")
    public List<CoursProgrammeResponse> mesCours(
        @RequestParam(required = false) Long anneeUniversitaireId,
        Authentication authentication
    ) {
        return emploiDuTempsService.mesCours(utilisateur(authentication), anneeUniversitaireId);
    }

    private Utilisateur utilisateur(Authentication authentication) {
        return utilisateurRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
    }
}
