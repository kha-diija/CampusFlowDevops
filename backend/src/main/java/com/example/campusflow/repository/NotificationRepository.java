package com.example.campusflow.repository;

import com.example.campusflow.entity.Notification;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @EntityGraph(attributePaths = "utilisateur")
    List<Notification> findByUtilisateurIdOrderByDateEnvoiDesc(Long utilisateurId);

    long countByUtilisateurIdAndLuFalse(Long utilisateurId);

    boolean existsByUtilisateurIdAndCodeEvenement(Long utilisateurId, String codeEvenement);
}
