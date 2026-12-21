package com.example.campusflow.repository;

import com.example.campusflow.entity.CoursProgramme;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CoursProgrammeRepository extends JpaRepository<CoursProgramme, Long> {
    List<CoursProgramme> findByEmploiDuTempsId(Long emploiDuTempsId);

    /**
     * Cours qui bloquent réellement la salle : uniquement ceux de la DERNIÈRE version
     * de l'emploi du temps de chaque année universitaire. Les anciennes versions restent
     * en base (historique) mais ne bloquent plus aucun créneau.
     */
    @Query("select c from CoursProgramme c join fetch c.emploiDuTemps e "
            + "join fetch e.anneeUniversitaire a where c.salle.id = :salleId "
            + "and e.version = (select max(e2.version) from EmploiDuTemps e2 "
            + "where e2.anneeUniversitaire.id = a.id)")
    List<CoursProgramme> findSchedulesForRoom(@Param("salleId") Long salleId);
}
