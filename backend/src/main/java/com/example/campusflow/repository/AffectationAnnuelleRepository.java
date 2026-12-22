package com.example.campusflow.repository;

import com.example.campusflow.entity.AffectationAnnuelle;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AffectationAnnuelleRepository extends JpaRepository<AffectationAnnuelle, Long> {
    List<AffectationAnnuelle> findBySalleId(Long salleId);
}