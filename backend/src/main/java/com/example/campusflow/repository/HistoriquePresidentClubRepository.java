package com.example.campusflow.repository;

import com.example.campusflow.entity.HistoriquePresidentClub;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoriquePresidentClubRepository extends JpaRepository<HistoriquePresidentClub, Long> {
    List<HistoriquePresidentClub> findByClubIdOrderByDateChangementDesc(Long clubId);
}