package com.example.campusflow.service;

import com.example.campusflow.dto.AdminDashboardStats;
import com.example.campusflow.enums.Role;
import com.example.campusflow.enums.StatutIncident;
import com.example.campusflow.enums.StatutReservation;
import com.example.campusflow.repository.IncidentRepository;
import com.example.campusflow.repository.ReservationRepository;
import com.example.campusflow.repository.SalleRepository;
import com.example.campusflow.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private final UtilisateurRepository utilisateurRepository;
    private final SalleRepository salleRepository;
    private final ReservationRepository reservationRepository;
    private final IncidentRepository incidentRepository;

    public AdminDashboardStats getStats() {
        long administrateurs = utilisateurRepository.countByRole(Role.ADMIN);
        long enseignants = utilisateurRepository.countByRole(Role.PROF);
        long etudiants = utilisateurRepository.countByRole(Role.ETUDIANT);
        long totalUtilisateurs = utilisateurRepository.count();

        long totalSalles = salleRepository.count();
        long sallesDisponibles = salleRepository.findAll().stream()
            .filter(salle -> Boolean.TRUE.equals(salle.getDisponible()))
            .filter(salle -> !incidentRepository.existsBySalleIdAndBloquantTrue(salle.getId()))
            .count();
        long reservationsEnAttente = reservationRepository.countByStatut(StatutReservation.EN_ATTENTE);
        long reservationsAcceptees = reservationRepository.countByStatut(StatutReservation.ACCEPTEE);
        long incidentsNonResolus = incidentRepository.countByStatutNot(StatutIncident.RESOLU);

        return new AdminDashboardStats(
            totalUtilisateurs,
            administrateurs,
            enseignants,
            etudiants,
            totalSalles,
            sallesDisponibles,
            reservationsEnAttente,
            reservationsAcceptees,
            incidentsNonResolus
        );
    }
}
