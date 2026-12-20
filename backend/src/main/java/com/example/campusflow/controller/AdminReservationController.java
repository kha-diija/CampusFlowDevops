package com.example.campusflow.controller;

import com.example.campusflow.dto.DecisionReservationRequest;
import com.example.campusflow.dto.DemandeAnnulationDto;
import com.example.campusflow.dto.ReservationDto;
import com.example.campusflow.dto.ReservationHistoriqueDto;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.repository.ReservationRepository;
import com.example.campusflow.repository.UtilisateurRepository;
import com.example.campusflow.service.ReservationService;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/admin/reservations")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminReservationController {

    private final ReservationService reservationService;
    private final ReservationRepository reservationRepository;
    private final UtilisateurRepository utilisateurRepository;

    @GetMapping
    public List<ReservationDto> toutes(
            @RequestParam(required = false) String statut,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Long demandeurId,
            @RequestParam(required = false) Long salleId,
            @RequestParam(required = false) LocalDate du,
            @RequestParam(required = false) LocalDate au) {
        return reservationService.toutes(statut, type, demandeurId, salleId, du, au);
    }

    @GetMapping("/stats")
    public Stats stats() {
        return new Stats(
                reservationRepository.countByStatut(com.example.campusflow.enums.StatutReservation.EN_ATTENTE),
                reservationRepository.countByStatut(com.example.campusflow.enums.StatutReservation.ACCEPTEE),
                reservationRepository.countByStatut(com.example.campusflow.enums.StatutReservation.REFUSEE),
                reservationRepository.countByStatut(com.example.campusflow.enums.StatutReservation.ANNULEE));
    }

    @GetMapping("/annulations")
    public List<ReservationDto> demandesAnnulation() {
        return reservationService.demandesAnnulation();
    }

    @GetMapping("/annulations/detail")
    public List<DemandeAnnulationDto> demandesAnnulationDetail() {
        return reservationService.demandesAnnulationDetail();
    }

    @GetMapping("/{id}")
    public ReservationDto detail(@PathVariable Long id, Authentication authentication) {
        return reservationService.detail(id, utilisateur(authentication), true);
    }

    @PostMapping("/{id}/accepter")
    public ReservationDto accepter(@PathVariable Long id, Authentication authentication) {
        return reservationService.accepter(id, utilisateur(authentication));
    }

    @PostMapping("/{id}/refuser")
    public ReservationDto refuser(@PathVariable Long id, @RequestBody DecisionReservationRequest request,
                                  Authentication authentication) {
        return reservationService.refuser(id, request.motif(), utilisateur(authentication));
    }

    @PostMapping("/{id}/annulation")
    public ReservationDto traiterAnnulation(@PathVariable Long id, @RequestParam boolean accepter,
                                            @RequestBody(required = false) DecisionReservationRequest request,
                                            Authentication authentication) {
        return reservationService.traiterAnnulation(id, accepter, request == null ? null : request.motif(),
                utilisateur(authentication));
    }

    @GetMapping("/{id}/occurrences")
    public List<?> occurrences(@PathVariable Long id, Authentication authentication) {
        return reservationService.occurrences(id, utilisateur(authentication), true);
    }

    @GetMapping("/{id}/historique")
    public List<ReservationHistoriqueDto> historique(@PathVariable Long id) {
        return reservationService.historique(id);
    }

    private Utilisateur utilisateur(Authentication authentication) {
        return utilisateurRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
    }

    public record Stats(long enAttente, long acceptees, long refusees, long annulees) { }
}
