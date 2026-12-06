package com.example.campusflow.repository;

import com.example.campusflow.entity.Incident;
import com.example.campusflow.enums.StatutIncident;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IncidentRepository extends JpaRepository<Incident, Long> {
    long countByStatutNot(StatutIncident statut);
    boolean existsBySalleIdAndStatutNot(Long salleId, StatutIncident statut);
}
