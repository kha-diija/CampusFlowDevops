// controller/DashboardController.java
package com.example.campusflow.controller;

import com.example.campusflow.dto.DashboardDto;
import com.example.campusflow.dto.DashboardPersonnelDto;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.repository.UtilisateurRepository;
import com.example.campusflow.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.example.campusflow.service.DashboardPersonnelService;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;
    private final DashboardPersonnelService dashboardPersonnelService;
    private final UtilisateurRepository utilisateurRepository;

    @GetMapping("/etudiant")
    @PreAuthorize("hasRole('ETUDIANT')")
    public DashboardDto etudiant(Authentication authentication) {
        return dashboardService.etudiant(utilisateur(authentication));
    }

    @GetMapping("/prof")
    @PreAuthorize("hasRole('PROF')")
    public DashboardPersonnelDto prof(Authentication authentication) {
        return dashboardPersonnelService.get(utilisateur(authentication));
    }

    private Utilisateur utilisateur(Authentication authentication) {
        return utilisateurRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
    }
}
