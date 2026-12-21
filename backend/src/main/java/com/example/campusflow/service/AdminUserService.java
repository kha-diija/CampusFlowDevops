package com.example.campusflow.service;

import com.example.campusflow.dto.AdminUserResponse;
import com.example.campusflow.dto.CreateUserRequest;
import com.example.campusflow.dto.ResetPasswordRequest;
import com.example.campusflow.dto.UpdateUserRequest;
import com.example.campusflow.dto.ClasseOptionDto;
import com.example.campusflow.dto.ClubOptionDto;
import com.example.campusflow.entity.Administrateur;
import com.example.campusflow.entity.Classe;
import com.example.campusflow.entity.ClubAssociation;
import com.example.campusflow.entity.Enseignant;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.enums.Role;
import com.example.campusflow.repository.ClasseRepository;
import com.example.campusflow.repository.EtudiantRepository;
import com.example.campusflow.repository.UtilisateurRepository;
import java.util.List;
import java.util.Objects;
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
    private final EtudiantRepository etudiantRepository;
    private final ClasseRepository classeRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final AdminClubService adminClubService;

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
                if (etudiantRepository.existsByCne(request.cne().trim())) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce CNE est déjà utilisé.");
                }
                Etudiant etudiant = new Etudiant();
                etudiant.setCne(request.cne().trim());
                etudiant.setResponsableClasse(classRepresentative(request));
                yield etudiant;
            }
        };

        utilisateur.setNom(request.nom().trim());
        utilisateur.setPrenom(request.prenom().trim());
        utilisateur.setEmail(email);
        utilisateur.setMotDePasse(passwordEncoder.encode(request.password()));
        utilisateur.setRole(request.role());
        utilisateur.setActif(true);
        if (utilisateur instanceof Etudiant etudiant) {
            etudiant.setClasses(chargerClasses(request.classeIds()));
            verifierResponsabilites(etudiant.getResponsableClasse(), clubPresident(request),
                etudiant.getClasses(), request.clubIds());
        }
        Utilisateur saved = utilisateurRepository.save(utilisateur);
        if (saved instanceof Etudiant etudiant && clubPresident(request)) {
            ClubAssociation club = adminClubService.chargerClubsActifs(request.clubIds()).get(0);
            adminClubService.affecterPresident(club, etudiant.getId());
        }
        auditService.enregistrerAction("UTILISATEUR_CREE:" + saved.getId(), null,
            "EMAIL=" + saved.getEmail() + ";ROLE=" + saved.getRole());
        return toResponse(saved);
    }

    @Transactional
    public AdminUserResponse update(Long id, UpdateUserRequest request) {
        Utilisateur utilisateur = findById(id);
        String ancienneValeur = resume(utilisateur);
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
            verifierCneUnique(request.cne(), id);
            etudiant.setCne(request.cne().trim());
            boolean responsableClasse = request.isClassRepresentative() != null
                ? request.isClassRepresentative()
                : request.responsableClasse() != null ? request.responsableClasse()
                : Boolean.TRUE.equals(etudiant.getResponsableClasse());
            boolean presidentClub = request.isClubPresident() != null
                ? request.isClubPresident() : etudiant.getClubPreside() != null;
            List<Classe> classes = request.classeIds() == null ? etudiant.getClasses() : chargerClasses(request.classeIds());
            List<Long> clubIds = request.clubIds() == null
                ? etudiant.getClubPreside() == null ? List.of() : List.of(etudiant.getClubPreside().getId())
                : request.clubIds();
            verifierResponsabilites(responsableClasse, presidentClub, classes, clubIds);
            etudiant.setResponsableClasse(responsableClasse);
            if (request.classeIds() != null) etudiant.setClasses(classes);
            utilisateurRepository.save(etudiant);
            List<ClubAssociation> clubsActuels = adminClubService.clubsPresidesPar(etudiant.getId());
            if (presidentClub) {
                ClubAssociation clubSelectionne = adminClubService.chargerClubsActifs(clubIds).get(0);
                if (!clubsActuels.isEmpty() && !clubsActuels.get(0).getId().equals(clubSelectionne.getId())) {
                    adminClubService.affecterPresident(clubsActuels.get(0), null);
                }
                adminClubService.affecterPresident(clubSelectionne, etudiant.getId());
            } else if (!clubsActuels.isEmpty()) {
                adminClubService.affecterPresident(clubsActuels.get(0), null);
            }
        }

        if (request.actif() != null) {
            setStatus(utilisateur, request.actif());
        }
        Utilisateur saved = utilisateurRepository.save(utilisateur);
        auditService.enregistrerAction("UTILISATEUR_MODIFIE:" + id, ancienneValeur, resume(saved));
        return toResponse(saved);
    }

    @Transactional
    public AdminUserResponse setStatus(Long id, boolean actif) {
        Utilisateur utilisateur = findById(id);
        boolean ancienStatut = Boolean.TRUE.equals(utilisateur.getActif());
        AdminUserResponse response = toResponse(setStatus(utilisateur, actif));
        if (ancienStatut != actif) {
            auditService.enregistrerAction("UTILISATEUR_STATUT:" + id,
                "ACTIF=" + ancienStatut, "ACTIF=" + actif);
        }
        return response;
    }

    @Transactional
    public void resetPassword(Long id, ResetPasswordRequest request) {
        Utilisateur utilisateur = findById(id);
        utilisateur.setMotDePasse(passwordEncoder.encode(request.newPassword()));
        utilisateurRepository.save(utilisateur);
        auditService.enregistrerAction("UTILISATEUR_MOT_DE_PASSE_REINITIALISE:" + id, null,
            "MOT_DE_PASSE_REINITIALISE");
    }

    private Utilisateur setStatus(Utilisateur utilisateur, boolean actif) {
        if (!actif && utilisateur.getRole() == Role.ADMIN && Boolean.TRUE.equals(utilisateur.getActif())) {
            long activeAdmins = utilisateurRepository.countByRoleAndActifTrue(Role.ADMIN);
            if (activeAdmins <= 1) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Impossible de désactiver le dernier administrateur actif.");
            }
        }
        if (!actif && utilisateur instanceof Etudiant etudiant && etudiant.getClubPreside() != null) {
            adminClubService.affecterPresident(etudiant.getClubPreside(), null);
        }
        utilisateur.setActif(actif);
        return utilisateurRepository.save(utilisateur);
    }

    private Utilisateur findById(Long id) {
        return utilisateurRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable."));
    }

    private void verifierCneUnique(String cne, Long id) {
        if (etudiantRepository.existsByCneAndIdNot(cne.trim(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce CNE est déjà utilisé.");
        }
    }

    private AdminUserResponse toResponse(Utilisateur utilisateur) {
        String matricule = utilisateur instanceof Enseignant enseignant ? enseignant.getMatricule() : null;
        String cne = utilisateur instanceof Etudiant etudiant ? etudiant.getCne() : null;
        Boolean responsable = utilisateur instanceof Etudiant etudiant ? etudiant.getResponsableClasse() : null;
        List<ClasseOptionDto> classes = utilisateur instanceof Etudiant etudiant
            ? etudiant.getClasses().stream()
                .map(classe -> new ClasseOptionDto(classe.getId(), classe.getNom(), classe.getFiliere(), classe.getNiveau()))
                .toList()
            : List.of();
        List<ClubOptionDto> clubs = utilisateur instanceof Etudiant etudiant
            ? adminClubService.clubsPresidesPar(etudiant.getId()).stream()
                .map(club -> new ClubOptionDto(club.getId(), club.getNom(), club.getActif())).toList()
            : List.of();
        Boolean president = utilisateur instanceof Etudiant ? !clubs.isEmpty() : null;
        return new AdminUserResponse(
            utilisateur.getId(), utilisateur.getNom(), utilisateur.getPrenom(), utilisateur.getEmail(),
            utilisateur.getRole(), utilisateur.getActif(), matricule, cne, responsable, classes,
            responsable, president, clubs);
    }

    private boolean classRepresentative(CreateUserRequest request) {
        return request.isClassRepresentative() != null ? request.isClassRepresentative()
            : Boolean.TRUE.equals(request.responsableClasse());
    }

    private boolean clubPresident(CreateUserRequest request) {
        return request.isClubPresident() != null ? request.isClubPresident()
            : request.clubIds() != null && !request.clubIds().isEmpty();
    }

    private void verifierResponsabilites(boolean responsableClasse, boolean presidentClub,
                                         List<Classe> classes, List<Long> clubIds) {
        if (!responsableClasse && !presidentClub) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Un étudiant doit avoir au moins une responsabilité : représentant de classe ou président de club.");
        }
        if (responsableClasse && (classes == null || classes.isEmpty())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Sélectionnez au moins une classe pour le responsable de classe.");
        }
        if (presidentClub && (clubIds == null || clubIds.size() != 1 || clubIds.get(0) == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Sélectionnez exactement un club actif pour le président de club.");
        }
        if (!presidentClub && clubIds != null && !clubIds.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Un club ne peut être attribué que si la responsabilité de président est activée.");
        }
    }

    private List<Classe> chargerClasses(List<Long> classeIds) {
        if (classeIds == null || classeIds.isEmpty()) {
            return List.of();
        }
        List<Long> ids = classeIds.stream().filter(Objects::nonNull).distinct().toList();
        List<Classe> classes = classeRepository.findAllById(ids);
        if (classes.size() != ids.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Une classe sélectionnée est introuvable.");
        }
        return classes;
    }

    private String resume(Utilisateur utilisateur) {
        String details = "EMAIL=" + utilisateur.getEmail() + ";ROLE=" + utilisateur.getRole()
            + ";ACTIF=" + utilisateur.getActif();
        if (utilisateur instanceof Enseignant enseignant) {
            details += ";MATRICULE=" + enseignant.getMatricule();
        }
        if (utilisateur instanceof Etudiant etudiant) {
            details += ";CNE=" + etudiant.getCne() + ";RESPONSABLE=" + etudiant.getResponsableClasse()
                + ";CLASSES=" + etudiant.getClasses().stream().map(Classe::getId).toList();
        }
        return details;
    }
}
