package com.example.campusflow.service;

import com.example.campusflow.dto.AdminClubRequest;
import com.example.campusflow.dto.AdminClubResponse;
import com.example.campusflow.entity.ClubAssociation;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.entity.HistoriquePresidentClub;
import com.example.campusflow.repository.ClubAssociationRepository;
import com.example.campusflow.repository.EtudiantRepository;
import com.example.campusflow.repository.HistoriquePresidentClubRepository;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AdminClubService {

    private final ClubAssociationRepository clubRepository;
    private final EtudiantRepository etudiantRepository;
    private final HistoriquePresidentClubRepository historiqueRepository;

    @Transactional(readOnly = true)
    public List<AdminClubResponse> findAll() {
        return clubRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AdminClubResponse> findActive() {
        return clubRepository.findAll().stream().filter(c -> Boolean.TRUE.equals(c.getActif()))
            .map(this::toResponse).toList();
    }

    @Transactional
    public AdminClubResponse create(AdminClubRequest request) {
        ClubAssociation club = new ClubAssociation();
        club.setNom(request.nom().trim());
        club.setDescription(request.description() == null ? null : request.description().trim());
        club.setEmail(request.email() == null || request.email().isBlank() ? null : request.email().trim());
        club.setActif(request.actif() == null || request.actif());
        clubRepository.save(club);
        affecterPresident(club, request.presidentId());
        return toResponse(clubRepository.save(club));
    }

    @Transactional
    public AdminClubResponse update(Long id, AdminClubRequest request) {
        ClubAssociation club = find(id);
        apply(club, request, false);
        return toResponse(clubRepository.save(club));
    }

    @Transactional
    public AdminClubResponse setStatus(Long id, boolean actif) {
        ClubAssociation club = find(id);
        if (!actif && club.getPresident() != null) {
            affecterPresident(club, null);
        }
        club.setActif(actif);
        return toResponse(clubRepository.save(club));
    }

    @Transactional
    public void delete(Long id) {
        ClubAssociation club = find(id);
        if (!club.getReservations().isEmpty() || !club.getAffectationsAnnuelles().isEmpty()
                || !historiqueRepository.findByClubIdOrderByDateChangementDesc(id).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Ce club possède un historique ou des réservations/affectations et ne peut pas être supprimé.");
        }
        if (club.getPresident() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Retirez le président avant de supprimer ce club.");
        }
        clubRepository.delete(club);
    }

    @Transactional
    public void affecterPresident(ClubAssociation club, Long presidentId) {
        Etudiant nouveau = presidentId == null ? null : etudiantRepository.findById(presidentId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Étudiant président introuvable."));
        if (nouveau != null && !Boolean.TRUE.equals(nouveau.getActif())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Un étudiant inactif ne peut pas présider un club.");
        }
        if (nouveau != null) {
            clubRepository.findByPresidentId(nouveau.getId()).stream()
                .filter(other -> !Objects.equals(other.getId(), club.getId()))
                .findFirst().ifPresent(other -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Un étudiant ne peut présider qu’un seul club à la fois.");
                });
        }
        if (nouveau != null && !Boolean.TRUE.equals(club.getActif())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seul un club actif peut recevoir un président.");
        }
        Long oldId = club.getPresident() == null ? null : club.getPresident().getId();
        if (Objects.equals(oldId, nouveau == null ? null : nouveau.getId())) return;
        enregistrerChangement(club, nouveau);
        if (club.getPresident() != null) club.getPresident().setClubPreside(null);
        club.setPresident(nouveau);
        if (nouveau != null) nouveau.setClubPreside(club);
    }

    @Transactional(readOnly = true)
    public ClubAssociation find(Long id) {
        return clubRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Club introuvable."));
    }

    @Transactional(readOnly = true)
    public List<ClubAssociation> chargerClubsActifs(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        List<Long> distinctIds = ids.stream().filter(Objects::nonNull).distinct().toList();
        List<ClubAssociation> clubs = clubRepository.findByIdInAndActifTrue(distinctIds);
        if (clubs.size() != distinctIds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Un club sélectionné est introuvable ou inactif.");
        }
        return clubs;
    }

    @Transactional(readOnly = true)
    public List<ClubAssociation> clubsPresidesPar(Long etudiantId) {
        return clubRepository.findByPresidentId(etudiantId);
    }

    private void apply(ClubAssociation club, AdminClubRequest request, boolean creating) {
        club.setNom(request.nom().trim());
        club.setDescription(request.description() == null ? null : request.description().trim());
        club.setEmail(request.email() == null || request.email().isBlank() ? null : request.email().trim());
        club.setActif(request.actif() == null ? (creating || Boolean.TRUE.equals(club.getActif())) : request.actif());
        affecterPresident(club, Boolean.TRUE.equals(club.getActif()) ? request.presidentId() : null);
    }

    private void enregistrerChangement(ClubAssociation club, Etudiant nouveau) {
        HistoriquePresidentClub historique = new HistoriquePresidentClub();
        historique.setClub(club);
        Etudiant ancien = club.getPresident();
        historique.setAncienPresidentId(ancien == null ? null : ancien.getId());
        historique.setAncienPresidentNom(nomComplet(ancien));
        historique.setNouveauPresidentId(nouveau == null ? null : nouveau.getId());
        historique.setNouveauPresidentNom(nomComplet(nouveau));
        historiqueRepository.save(historique);
    }

    private AdminClubResponse toResponse(ClubAssociation club) {
        List<AdminClubResponse.PresidentHistory> history = historiqueRepository
            .findByClubIdOrderByDateChangementDesc(club.getId()).stream()
            .map(item -> new AdminClubResponse.PresidentHistory(item.getAncienPresidentId(),
                item.getAncienPresidentNom(), item.getNouveauPresidentId(), item.getNouveauPresidentNom(),
                item.getDateChangement())).toList();
        return new AdminClubResponse(club.getId(), club.getNom(), club.getDescription(), club.getEmail(),
            club.getActif(), club.getPresident() == null ? null : club.getPresident().getId(),
            nomComplet(club.getPresident()), history);
    }

    private String nomComplet(Etudiant etudiant) {
        return etudiant == null ? null : etudiant.getPrenom() + " " + etudiant.getNom();
    }
}