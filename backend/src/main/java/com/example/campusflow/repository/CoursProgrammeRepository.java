package com.example.campusflow.repository;

import com.example.campusflow.entity.CoursProgramme;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CoursProgrammeRepository extends JpaRepository<CoursProgramme, Long> {
    List<CoursProgramme> findByEmploiDuTempsId(Long emploiDuTempsId);
}
