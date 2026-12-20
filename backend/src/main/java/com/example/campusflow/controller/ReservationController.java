package com.example.campusflow.controller;

import com.example.campusflow.dto.AnnulationReservationRequest;
import com.example.campusflow.dto.OccurrenceReservationDto;
import com.example.campusflow.dto.ReservationDto;
import com.example.campusflow.dto.ReservationRequest;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.repository.UtilisateurRepository;
import com.example.campusflow.service.ReservationService;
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
@RequestMapping("/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;
    private final UtilisateurRepository utilisateurRepository;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationDto creer(@RequestBody ReservationRequest request, Authentication authentication) {
        return reservationService.creer(request, utilisateur(authentication));
    }

    @GetMapping({"", "/mes"})
    public List<ReservationDto> mesReservations(Authentication authentication) {
        return reservationService.mesReservations(utilisateur(authentication));
    }

    @GetMapping("/{id}")
    public ReservationDto detail(@PathVariable Long id, Authentication authentication) {
        return reservationService.detail(id, utilisateur(authentication), false);
    }

    @GetMapping("/{id}/occurrences")
    public List<OccurrenceReservationDto> occurrences(@PathVariable Long id, Authentication authentication) {
        return reservationService.occurrences(id, utilisateur(authentication), false);
    }

    @PostMapping("/{id}/annulation")
    public ReservationDto annulerOuDemanderAnnulation(
        @PathVariable Long id,
        @RequestBody(required = false) AnnulationReservationRequest request,
        Authentication authentication
    ) {
        return reservationService.annulerOuDemanderAnnulation(id, utilisateur(authentication), request);
    }

    private Utilisateur utilisateur(Authentication authentication) {
        return utilisateurRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
    }
}
