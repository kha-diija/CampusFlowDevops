package com.example.campusflow.repository;

import com.example.campusflow.entity.Etudiant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {

    boolean existsByCne(String cne);
    boolean existsByCneAndIdNot(String cne, Long id);

    @Query("select distinct e from Etudiant e join e.classes c "
        + "where e.responsableClasse = true and e.actif = true and c.id in :classeIds")
    List<Etudiant> findRepresentantsActifs(@Param("classeIds") Collection<Long> classeIds);
}
