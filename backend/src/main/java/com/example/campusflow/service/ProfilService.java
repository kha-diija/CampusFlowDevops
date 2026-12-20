package com.example.campusflow.service;

import com.example.campusflow.dto.ChangePasswordRequest;
import com.example.campusflow.dto.ClasseOptionDto;
import com.example.campusflow.dto.ProfilResponse;
import com.example.campusflow.dto.ProfilUpdateRequest;
import com.example.campusflow.entity.Enseignant;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.entity.Utilisateur;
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
public class ProfilService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public ProfilResponse consulter(Utilisateur utilisateur) {
        return toResponse(utilisateur);
    }

    @Transactional
    public ProfilResponse modifier(Utilisateur utilisateur, ProfilUpdateRequest request) {
        String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);
        utilisateurRepository.findByEmail(email).ifPresent(existing -> {
            if (!existing.getId().equals(utilisateur.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette adresse e-mail est déjà utilisée.");
            }
        });

        String ancienneValeur = "NOM=" + utilisateur.getNom() + ";PRENOM=" + utilisateur.getPrenom()
            + ";EMAIL=" + utilisateur.getEmail();
        utilisateur.setNom(request.nom().trim());
        utilisateur.setPrenom(request.prenom().trim());
        utilisateur.setEmail(email);
        Utilisateur saved = utilisateurRepository.save(utilisateur);
        auditService.enregistrer(saved, "PROFIL_MODIFIE:" + saved.getId(), ancienneValeur,
            "NOM=" + saved.getNom() + ";PRENOM=" + saved.getPrenom() + ";EMAIL=" + saved.getEmail());
        return toResponse(saved);
    }

    @Transactional
    public void changerMotDePasse(Utilisateur utilisateur, ChangePasswordRequest request) {
        if (!passwordEncoder.matches(request.currentPassword(), utilisateur.getMotDePasse())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le mot de passe actuel est incorrect.");
        }
        if (passwordEncoder.matches(request.newPassword(), utilisateur.getMotDePasse())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Le nouveau mot de passe doit être différent du mot de passe actuel.");
        }
        utilisateur.setMotDePasse(passwordEncoder.encode(request.newPassword()));
        utilisateurRepository.save(utilisateur);
        auditService.enregistrer(utilisateur, "PROFIL_MOT_DE_PASSE_MODIFIE:" + utilisateur.getId(), null,
            "MOT_DE_PASSE_MODIFIE");
    }

    private ProfilResponse toResponse(Utilisateur utilisateur) {
        String matricule = utilisateur instanceof Enseignant enseignant ? enseignant.getMatricule() : null;
        String cne = utilisateur instanceof Etudiant etudiant ? etudiant.getCne() : null;
        Boolean responsable = utilisateur instanceof Etudiant etudiant ? etudiant.getResponsableClasse() : null;
        List<ClasseOptionDto> classes = utilisateur instanceof Etudiant etudiant
            ? etudiant.getClasses().stream()
                .map(classe -> new ClasseOptionDto(classe.getId(), classe.getNom(), classe.getFiliere(), classe.getNiveau()))
                .toList()
            : List.of();
        return new ProfilResponse(utilisateur.getId(), utilisateur.getNom(), utilisateur.getPrenom(),
            utilisateur.getEmail(), utilisateur.getRole(), utilisateur.getActif(), matricule, cne,
            responsable, classes);
    }
}
