package com.example.campusflow.repository;

import com.example.campusflow.entity.Salle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface SalleRepository extends JpaRepository<Salle, Long> {
    long countByDisponibleTrue();
    java.util.Optional<Salle> findByNomIgnoreCase(String nom);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Salle s where s.id = :id")
    Optional<Salle> findByIdForUpdate(@Param("id") Long id);

}
