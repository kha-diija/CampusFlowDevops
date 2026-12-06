package com.example.campusflow.repository;

import com.example.campusflow.entity.Classe;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClasseRepository extends JpaRepository<Classe, Long> {
    Optional<Classe> findByNomIgnoreCase(String nom);
}
