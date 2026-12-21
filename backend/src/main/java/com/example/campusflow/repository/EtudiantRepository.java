package com.example.campusflow.repository;

import com.example.campusflow.entity.Etudiant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {

    @Query("select distinct e from Etudiant e join e.classes c "
        + "where e.responsableClasse = true and e.actif = true and c.id in :classeIds")
    List<Etudiant> findRepresentantsActifs(@Param("classeIds") Collection<Long> classeIds);

    /** Responsables actifs d'une classe (hors l'étudiant {@code excludeId}), pour limiter à 2 par classe. */
    @Query("select distinct e from Etudiant e join e.classes c "
        + "where e.responsableClasse = true and e.actif = true and c.id = :classeId and e.id <> :excludeId "
        + "order by e.nom, e.prenom")
    List<Etudiant> findResponsablesActifsDeClasse(@Param("classeId") Long classeId,
                                                  @Param("excludeId") Long excludeId);

    boolean existsByCneIgnoreCase(String cne);

    boolean existsByCneIgnoreCaseAndIdNot(String cne, Long id);
}
