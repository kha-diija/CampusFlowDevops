package com.example.campusflow.repository;

import com.example.campusflow.entity.EmploiDuTemps;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmploiDuTempsRepository extends JpaRepository<EmploiDuTemps, Long> {
    List<EmploiDuTemps> findByAnneeUniversitaireIdOrderByVersionDesc(Long anneeUniversitaireId);
    Optional<EmploiDuTemps> findTopByAnneeUniversitaireIdOrderByVersionDesc(Long anneeUniversitaireId);
}
