package com.example.campusflow.repository;

import com.example.campusflow.entity.Incident;
import com.example.campusflow.enums.StatutIncident;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IncidentRepository extends JpaRepository<Incident, Long> {
    long countByStatut(StatutIncident statut);
    long countByStatutNot(StatutIncident statut);
    boolean existsBySalleIdAndStatutNot(Long salleId, StatutIncident statut);
    boolean existsBySalleIdAndStatutIn(Long salleId, Collection<StatutIncident> statuts);
    boolean existsBySalleIdAndBloquantTrue(Long salleId);
    boolean existsBySalleIdAndBloquantTrueAndIdNot(Long salleId, Long id);
    boolean existsBySalleId(Long salleId);
    long countByBloquantTrue();
    List<Incident> findByUtilisateurIdOrderByDateSignalementDesc(Long utilisateurId);
    Optional<Incident> findByIdAndUtilisateurId(Long id, Long utilisateurId);
    List<Incident> findBySalleIdOrderByDateSignalementDesc(Long salleId);
    List<Incident> findByDateSignalementBetweenOrderByDateSignalementDesc(LocalDateTime start, LocalDateTime end);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Incident i where i.id = :id")
    Optional<Incident> findByIdForUpdate(@Param("id") Long id);

    @Modifying
    @Query(value = "update incident i set bloquant = case when i.statut = 'RESOLU' then false else true end "
            + "where not exists (select 1 from historique h where h.action = 'INCIDENT_CREE:' || cast(i.id as varchar))",
            nativeQuery = true)
    int initialiserBlocagesIncidentsHistoriques();
}
