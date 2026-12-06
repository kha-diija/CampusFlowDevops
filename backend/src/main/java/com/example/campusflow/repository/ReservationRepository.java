package com.example.campusflow.repository;

import com.example.campusflow.entity.Reservation;
import com.example.campusflow.enums.StatutReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    long countByStatut(StatutReservation statut);

    @Query("select count(r) > 0 from Reservation r where r.salle.id = :salleId and r.statut in :statuts")
    boolean existsBySalleIdAndStatutIn(@Param("salleId") Long salleId,
                                       @Param("statuts") Collection<StatutReservation> statuts);
}
