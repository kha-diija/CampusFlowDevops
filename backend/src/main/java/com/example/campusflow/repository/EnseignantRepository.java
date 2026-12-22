package com.example.campusflow.repository;

import com.example.campusflow.entity.Enseignant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnseignantRepository extends JpaRepository<Enseignant, Long> {
    Optional<Enseignant> findByMatriculeIgnoreCase(String matricule);
}
