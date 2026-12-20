package com.example.campusflow.service;

import com.example.campusflow.dto.DashboardDto;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.enums.StatutReservation;
import com.example.campusflow.repository.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DashboardService {
    private final ReservationRepository reservationRepository;

    @Transactional(readOnly = true)
    public DashboardDto etudiant(Utilisateur utilisateur) {
        Long id = utilisateur.getId();
        return new DashboardDto(
                reservationRepository.countByUtilisateurIdAndStatut(id, StatutReservation.EN_ATTENTE),
                reservationRepository.countByUtilisateurIdAndStatut(id, StatutReservation.ACCEPTEE),
                reservationRepository.countByUtilisateurIdAndStatut(id, StatutReservation.REFUSEE),
                reservationRepository.countByUtilisateurIdAndStatut(id, StatutReservation.ANNULEE));
    }
}