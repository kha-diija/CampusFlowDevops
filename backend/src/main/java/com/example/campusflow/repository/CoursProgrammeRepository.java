package com.example.campusflow.repository;

import com.example.campusflow.entity.CoursProgramme;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CoursProgrammeRepository extends JpaRepository<CoursProgramme, Long> {
    List<CoursProgramme> findByEmploiDuTempsId(Long emploiDuTempsId);

    @Query("select c from CoursProgramme c join fetch c.emploiDuTemps e "
            + "join fetch e.anneeUniversitaire where c.salle.id = :salleId")
    List<CoursProgramme> findSchedulesForRoom(@Param("salleId") Long salleId);
}
