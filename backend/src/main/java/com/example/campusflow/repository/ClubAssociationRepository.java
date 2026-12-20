package com.example.campusflow.repository;

import com.example.campusflow.entity.ClubAssociation;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClubAssociationRepository extends JpaRepository<ClubAssociation, Long> {
	List<ClubAssociation> findByPresidentId(Long presidentId);
}