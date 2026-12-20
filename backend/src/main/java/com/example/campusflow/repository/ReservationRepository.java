package com.example.campusflow.repository;

import com.example.campusflow.entity.Reservation;
import com.example.campusflow.enums.StatutReservation;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Collection;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    long countByStatut(StatutReservation statut);
    long countByUtilisateurIdAndStatut(Long utilisateurId, StatutReservation statut);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reservation r where r.id = :id")
    Optional<Reservation> findByIdForUpdate(@Param("id") Long id);
    boolean existsBySalleIdAndStatutIn(Long salleId, Collection<StatutReservation> statuts);
    List<Reservation> findByUtilisateurIdOrderByDateCreationDesc(Long utilisateurId);
    List<Reservation> findBySalleIdAndStatutIn(Long salleId, Collection<StatutReservation> statuts);
    List<Reservation> findByStatutOrderByDateCreationAsc(StatutReservation statut);
}
