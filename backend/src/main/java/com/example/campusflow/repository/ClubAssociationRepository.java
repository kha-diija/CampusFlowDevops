package com.example.campusflow.repository;

import com.example.campusflow.entity.ClubAssociation;
import java.util.List;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClubAssociationRepository extends JpaRepository<ClubAssociation, Long> {
	List<ClubAssociation> findByPresidentId(Long presidentId);
	List<ClubAssociation> findByPresidentIdAndActifTrue(Long presidentId);
	List<ClubAssociation> findByIdInAndActifTrue(Collection<Long> ids);
}