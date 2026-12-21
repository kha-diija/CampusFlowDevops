package com.example.campusflow.service;

import com.example.campusflow.dto.AdminUserResponse;
import com.example.campusflow.dto.ClasseOptionDto;
import com.example.campusflow.dto.CreateUserRequest;
import com.example.campusflow.dto.ResetPasswordRequest;
import com.example.campusflow.dto.UpdateUserRequest;
import com.example.campusflow.entity.Administrateur;
import com.example.campusflow.entity.Classe;
import com.example.campusflow.entity.ClubAssociation;
import com.example.campusflow.entity.Enseignant;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.enums.Role;
import com.example.campusflow.repository.ClasseRepository;
import com.example.campusflow.repository.ClubAssociationRepository;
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
    private final ClasseRepository classeRepository;
    private final ClubAssociationRepository clubRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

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
                // true = responsable de classe, false = responsable de club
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

        ClubAssociation clubAAffecter = null;
        if (utilisateur instanceof Etudiant etudiant) {
            if (Boolean.TRUE.equals(etudiant.getResponsableClasse())) {
                List<Classe> classes = chargerClasses(request.classeIds());
                if (classes.isEmpty()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Un responsable de classe doit être rattaché à au moins une classe.");
                }
                etudiant.setClasses(classes);
            } else {
                clubAAffecter = resoudreClub(request.clubNom(), null);
                etudiant.setClasses(chargerClasses(request.classeIds()));
            }
        }
        Utilisateur saved = utilisateurRepository.save(utilisateur);
        if (clubAAffecter != null && saved instanceof Etudiant etudiantSauve) {
            clubAAffecter.setPresident(etudiantSauve);
            clubRepository.save(clubAAffecter);
        }
        auditService.enregistrerAction("UTILISATEUR_CREE:" + saved.getId(), null,
            "EMAIL=" + saved.getEmail() + ";ROLE=" + saved.getRole());
        return toResponse(saved);
    }

    @Transactional
    public AdminUserResponse update(Long id, UpdateUserRequest request, Utilisateur acteur) {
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
            etudiant.setCne(request.cne().trim());
            boolean responsableClasse = Boolean.TRUE.equals(request.responsableClasse());
            etudiant.setResponsableClasse(responsableClasse);
            if (request.classeIds() != null) {
                etudiant.setClasses(chargerClasses(request.classeIds()));
            }
            if (responsableClasse) {
                if (etudiant.getClasses().isEmpty()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Un responsable de classe doit être rattaché à au moins une classe.");
                }
                // Un responsable de classe ne préside plus de club.
                for (ClubAssociation club : clubRepository.findByPresidentId(etudiant.getId())) {
                    club.setPresident(null);
                    clubRepository.save(club);
                }
            } else {
                ClubAssociation actuel = clubRepository.findByPresidentId(etudiant.getId()).stream()
                    .findFirst().orElse(null);
                String nomDemande = request.clubNom() == null ? null : request.clubNom().trim();
                if (actuel == null) {
                    ClubAssociation club = resoudreClub(nomDemande, etudiant.getId());
                    club.setPresident(etudiant);
                    clubRepository.save(club);
                } else if (nomDemande != null && !nomDemande.isBlank()
                           && !nomDemande.equalsIgnoreCase(actuel.getNom())) {
                    clubRepository.findByNomIgnoreCase(nomDemande).ifPresent(autre -> {
                        if (!autre.getId().equals(actuel.getId())) {
                            throw new ResponseStatusException(HttpStatus.CONFLICT,
                                "Un club portant ce nom existe déjà.");
                        }
                    });
                    actuel.setNom(nomDemande);
                    clubRepository.save(actuel);
                }
            }
        }

        if (request.actif() != null) {
            appliquerStatut(utilisateur, request.actif(), acteur);
        }
        Utilisateur saved = utilisateurRepository.save(utilisateur);
        auditService.enregistrerAction("UTILISATEUR_MODIFIE:" + id, ancienneValeur, resume(saved));
        return toResponse(saved);
    }

    @Transactional
    public AdminUserResponse setStatus(Long id, boolean actif, Utilisateur acteur) {
        Utilisateur utilisateur = findById(id);
        boolean ancienStatut = Boolean.TRUE.equals(utilisateur.getActif());
        AdminUserResponse response = toResponse(appliquerStatut(utilisateur, actif, acteur));
        if (ancienStatut != actif) {
            auditService.enregistrerAction("UTILISATEUR_STATUT:" + id,
                "ACTIF=" + ancienStatut, "ACTIF=" + actif);
        }
        return response;
    }

    @Transactional
    public void resetPassword(Long id, ResetPasswordRequest request, Utilisateur acteur) {
        Utilisateur utilisateur = findById(id);
        // Un administrateur ne peut pas changer le mot de passe d'un AUTRE administrateur.
        if (utilisateur.getRole() == Role.ADMIN && (acteur == null || !acteur.getId().equals(utilisateur.getId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Un administrateur ne peut pas modifier le mot de passe d'un autre administrateur.");
        }
        utilisateur.setMotDePasse(passwordEncoder.encode(request.newPassword()));
        utilisateurRepository.save(utilisateur);
        auditService.enregistrerAction("UTILISATEUR_MOT_DE_PASSE_REINITIALISE:" + id, null,
            "MOT_DE_PASSE_REINITIALISE");
    }

    /**
     * Règles de désactivation :
     *  - un administrateur ne peut JAMAIS désactiver le compte d'un autre administrateur ;
     *  - il peut désactiver son propre compte, sauf s'il est le dernier administrateur actif.
     */
    private Utilisateur appliquerStatut(Utilisateur cible, boolean actif, Utilisateur acteur) {
        boolean desactivationAdmin = !actif && cible.getRole() == Role.ADMIN
            && Boolean.TRUE.equals(cible.getActif());
        if (desactivationAdmin) {
            boolean surSoiMeme = acteur != null && acteur.getId().equals(cible.getId());
            if (!surSoiMeme) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Un administrateur ne peut pas désactiver le compte d'un autre administrateur.");
            }
            if (utilisateurRepository.countByRoleAndActifTrue(Role.ADMIN) <= 1) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Impossible de désactiver le dernier administrateur actif.");
            }
        }
        cible.setActif(actif);
        return utilisateurRepository.save(cible);
    }

    /** Retourne le club à affecter : le crée s'il n'existe pas, refuse s'il a déjà un autre président. */
    private ClubAssociation resoudreClub(String clubNom, Long etudiantId) {
        if (clubNom == null || clubNom.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Un responsable de club doit être associé à un club (nom du club obligatoire).");
        }
        String nom = clubNom.trim();
        return clubRepository.findByNomIgnoreCase(nom)
            .map(club -> {
                if (club.getPresident() != null && !club.getPresident().getId().equals(etudiantId)) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Ce club a déjà un responsable.");
                }
                return club;
            })
            .orElseGet(() -> {
                ClubAssociation club = new ClubAssociation();
                club.setNom(nom);
                return clubRepository.save(club);
            });
    }

    private Utilisateur findById(Long id) {
        return utilisateurRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable."));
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
        String clubNom = utilisateur instanceof Etudiant etudiant && !Boolean.TRUE.equals(etudiant.getResponsableClasse())
            ? clubRepository.findByPresidentId(etudiant.getId()).stream().map(ClubAssociation::getNom).findFirst().orElse(null)
            : null;
        return new AdminUserResponse(
            utilisateur.getId(), utilisateur.getNom(), utilisateur.getPrenom(), utilisateur.getEmail(),
            utilisateur.getRole(), utilisateur.getActif(), matricule, cne, responsable, classes, clubNom);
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
            details += ";CNE=" + etudiant.getCne() + ";RESPONSABLE_CLASSE=" + etudiant.getResponsableClasse()
                + ";CLASSES=" + etudiant.getClasses().stream().map(Classe::getId).toList();
        }
        return details;
    }
}
