package com.example.campusflow.repository;

import com.example.campusflow.entity.Notification;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @EntityGraph(attributePaths = "utilisateur")
    List<Notification> findByUtilisateurIdOrderByDateEnvoiDesc(Long utilisateurId);

    long countByUtilisateurIdAndLuFalse(Long utilisateurId);

    boolean existsByUtilisateurIdAndCodeEvenement(Long utilisateurId, String codeEvenement);

    List<Notification> findByEmailEnvoyeFalse();

    @Query("select n from Notification n join fetch n.utilisateur u where n.id = :id")
    Optional<Notification> findByIdWithUtilisateur(@Param("id") Long id);
}
