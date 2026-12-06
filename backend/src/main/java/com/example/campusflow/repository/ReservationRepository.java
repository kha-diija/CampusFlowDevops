package com.example.campusflow.repository;

import com.example.campusflow.entity.Reservation;
import com.example.campusflow.enums.StatutReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    long countByStatut(StatutReservation statut);

<<<<<<< HEAD
    @Query("select count(r) > 0 from Reservation r where r.salle.id = :salleId and r.statut in :statuts")
    boolean existsBySalleIdAndStatutIn(@Param("salleId") Long salleId,
                                       @Param("statuts") Collection<StatutReservation> statuts);
=======
    // Chevauchement : début existant < fin demandée ET fin existante > début demandé
    boolean existsBySalleIdAndStatutAndDateDebutLessThanAndDateFinGreaterThan(
            Long salleId, StatutReservation statut, LocalDateTime fin, LocalDateTime debut);

    @Query("select r from Reservation r join fetch r.salle "
            + "where r.utilisateur.id = :uid order by r.dateDebut desc")
    List<Reservation> findByUtilisateurId(@Param("uid") Long uid);

    /** Nombre de réservations confirmées qui chevauchent la période donnée (avertissement, RG-EMP-12). */
    long countBySalleIdAndStatutAndDateDebutLessThanAndDateFinGreaterThan(
            Long salleId, StatutReservation statut, LocalDateTime fin, LocalDateTime debut);

        List<Reservation> findBySalleIdAndStatutAndDateDebutLessThanAndDateFinGreaterThanOrderByDateDebutAsc(
            Long salleId, StatutReservation statut, LocalDateTime fin, LocalDateTime debut);
>>>>>>> origin/dev
}
