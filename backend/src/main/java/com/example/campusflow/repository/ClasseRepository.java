package com.example.campusflow.repository;

import com.example.campusflow.entity.Classe;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClasseRepository extends JpaRepository<Classe, Long> {
    Optional<Classe> findByNomIgnoreCase(String nom);

    /** Verrouille les classes : deux administrateurs ne peuvent pas dépasser ensemble le quota de responsables. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Classe c where c.id in :ids order by c.id")
    List<Classe> findAllByIdInForUpdate(@Param("ids") Collection<Long> ids);
}
