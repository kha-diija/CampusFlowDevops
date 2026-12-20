package com.example.campusflow.controller;

import com.example.campusflow.dto.ChangePasswordRequest;
import com.example.campusflow.dto.ProfilResponse;
import com.example.campusflow.dto.ProfilUpdateRequest;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.repository.UtilisateurRepository;
import com.example.campusflow.service.ProfilService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/profil")
@RequiredArgsConstructor
public class ProfilController {

    private final ProfilService profilService;
    private final UtilisateurRepository utilisateurRepository;

    @GetMapping
    public ProfilResponse consulter(Authentication authentication) {
        return profilService.consulter(utilisateur(authentication));
    }

    @PutMapping
    public ProfilResponse modifier(@Valid @RequestBody ProfilUpdateRequest request, Authentication authentication) {
        return profilService.modifier(utilisateur(authentication), request);
    }

    @PostMapping("/mot-de-passe")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changerMotDePasse(@Valid @RequestBody ChangePasswordRequest request, Authentication authentication) {
        profilService.changerMotDePasse(utilisateur(authentication), request);
    }

    private Utilisateur utilisateur(Authentication authentication) {
        return utilisateurRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
    }
}
