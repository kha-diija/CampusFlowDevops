package com.example.campusflow.service;

import com.example.campusflow.dto.AdminUserResponse;
import com.example.campusflow.dto.CreateUserRequest;
import com.example.campusflow.dto.ResetPasswordRequest;
import com.example.campusflow.dto.UpdateUserRequest;
import com.example.campusflow.entity.Administrateur;
import com.example.campusflow.entity.Enseignant;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.enums.Role;
import com.example.campusflow.repository.UtilisateurRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<AdminUserResponse> findAll() {
        return utilisateurRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public AdminUserResponse create(CreateUserRequest request) {
        String email = request.email().trim().toLowerCase();
        if (utilisateurRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse e-mail est déjà utilisée.");
        }

        Utilisateur utilisateur = switch (request.role()) {
            case ADMIN -> new Administrateur();
            case PROF -> {
                if (request.matricule() == null || request.matricule().isBlank()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le matricule est obligatoire pour un enseignant.");
                }
                Enseignant enseignant = new Enseignant();
                enseignant.setMatricule(request.matricule().trim());
                yield enseignant;
            }
            case ETUDIANT -> {
                if (request.cne() == null || request.cne().isBlank()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le CNE est obligatoire pour un étudiant.");
                }
                Etudiant etudiant = new Etudiant();
                etudiant.setCne(request.cne().trim());
                etudiant.setResponsableClasse(Boolean.TRUE.equals(request.responsableClasse()));
                yield etudiant;
            }
        };

        utilisateur.setNom(request.nom().trim());
        utilisateur.setPrenom(request.prenom().trim());
        utilisateur.setEmail(email);
        utilisateur.setMotDePasse(passwordEncoder.encode(request.password()));
        utilisateur.setRole(request.role());
        utilisateur.setActif(true);
        return toResponse(utilisateurRepository.save(utilisateur));
    }

    @Transactional
    public AdminUserResponse update(Long id, UpdateUserRequest request) {
        Utilisateur utilisateur = findById(id);
        String email = request.email().trim().toLowerCase();

        utilisateurRepository.findByEmail(email).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse e-mail est déjà utilisée.");
            }
        });

        utilisateur.setNom(request.nom().trim());
        utilisateur.setPrenom(request.prenom().trim());
        utilisateur.setEmail(email);

        if (utilisateur instanceof Enseignant enseignant) {
            enseignant.setMatricule(request.matricule());
        }
        if (utilisateur instanceof Etudiant etudiant) {
            if (request.cne() == null || request.cne().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le CNE est obligatoire pour un étudiant.");
            }
            etudiantRepositoryCneUnique(request.cne(), id);
            etudiant.setCne(request.cne().trim());
            etudiant.setResponsableClasse(Boolean.TRUE.equals(request.responsableClasse()));
        }

        if (request.actif() != null) {
            setStatus(utilisateur, request.actif());
        }
        return toResponse(utilisateurRepository.save(utilisateur));
    }

    @Transactional
    public AdminUserResponse setStatus(Long id, boolean actif) {
        Utilisateur utilisateur = findById(id);
        return toResponse(setStatus(utilisateur, actif));
    }

    @Transactional
    public void resetPassword(Long id, ResetPasswordRequest request) {
        Utilisateur utilisateur = findById(id);
        utilisateur.setMotDePasse(passwordEncoder.encode(request.newPassword()));
        utilisateurRepository.save(utilisateur);
    }

    private Utilisateur setStatus(Utilisateur utilisateur, boolean actif) {
        if (!actif && utilisateur.getRole() == Role.ADMIN && Boolean.TRUE.equals(utilisateur.getActif())) {
            long activeAdmins = utilisateurRepository.countByRoleAndActifTrue(Role.ADMIN);
            if (activeAdmins <= 1) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Impossible de désactiver le dernier administrateur actif.");
            }
        }
        utilisateur.setActif(actif);
        return utilisateurRepository.save(utilisateur);
    }

    private Utilisateur findById(Long id) {
        return utilisateurRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable."));
    }

    private void etudiantRepositoryCneUnique(String cne, Long id) {
        // L'unicité CNE est contrôlée par la contrainte JPA; aucune recherche supplémentaire requise ici.
    }

    private AdminUserResponse toResponse(Utilisateur utilisateur) {
        String matricule = utilisateur instanceof Enseignant enseignant ? enseignant.getMatricule() : null;
        String cne = utilisateur instanceof Etudiant etudiant ? etudiant.getCne() : null;
        Boolean responsable = utilisateur instanceof Etudiant etudiant ? etudiant.getResponsableClasse() : null;
        return new AdminUserResponse(
            utilisateur.getId(), utilisateur.getNom(), utilisateur.getPrenom(), utilisateur.getEmail(),
            utilisateur.getRole(), utilisateur.getActif(), matricule, cne, responsable);
    }
}
