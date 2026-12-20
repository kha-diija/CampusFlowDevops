package com.example.campusflow.repository;

import com.example.campusflow.entity.Utilisateur;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {
    Optional<Utilisateur> findByEmail(String email);
    boolean existsByEmail(String email);
    long countByRole(com.example.campusflow.enums.Role role);
    long countByRoleAndActifTrue(com.example.campusflow.enums.Role role);
    List<Utilisateur> findByRoleAndActifTrue(com.example.campusflow.enums.Role role);
}
