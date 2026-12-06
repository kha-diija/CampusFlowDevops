package com.example.campusflow.repository;

import com.example.campusflow.entity.Salle;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalleRepository extends JpaRepository<Salle, Long> {
    long countByDisponibleTrue();
    java.util.Optional<Salle> findByNomIgnoreCase(String nom);
}
