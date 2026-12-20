package com.example.campusflow.service;

import com.example.campusflow.dto.AnnonceDto;
import com.example.campusflow.dto.AnnonceRequest;
import com.example.campusflow.entity.Annonce;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.enums.CibleAnnonce;
import com.example.campusflow.enums.Role;
import com.example.campusflow.repository.AnnonceRepository;
import com.example.campusflow.repository.UtilisateurRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AnnonceService {

    private final AnnonceRepository repository;
    private final UtilisateurRepository utilisateurRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<AnnonceDto> listerPubliees(String query) {
        return listerPubliees(null, query);
    }

    @Transactional(readOnly = true)
    public List<AnnonceDto> listerPubliees(Utilisateur utilisateur, String query) {
        LocalDateTime now = LocalDateTime.now();
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return Stream.concat(
                repository.findByDatePublicationLessThanEqualAndDateExpirationIsNullOrderByDatePublicationDesc(now).stream(),
                repository.findByDatePublicationLessThanEqualAndDateExpirationAfterOrderByDatePublicationDesc(now, now).stream())
            .filter(annonce -> utilisateur == null || cibleAutorisee(annonce, utilisateur.getRole()))
            .filter(annonce -> needle.isEmpty() || annonce.getTitre().toLowerCase(Locale.ROOT).contains(needle)
                || annonce.getContenu().toLowerCase(Locale.ROOT).contains(needle))
            .distinct()
            .map(this::toDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<AnnonceDto> listerPourAdministration() {
        return repository.findAllByOrderByDatePublicationDesc().stream().map(this::toDto).toList();
    }

    @Transactional
    public AnnonceDto creer(AnnonceRequest request) {
        Utilisateur auteur = utilisateurCourant();
        if (!(auteur instanceof com.example.campusflow.entity.Administrateur administrateur)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Un administrateur est requis.");
        }
        Annonce annonce = new Annonce();
        annonce.setAdministrateur(administrateur);
        annonce.setAuteur(administrateur);
        appliquer(annonce, request, true);
        Annonce saved = repository.save(annonce);
        auditService.enregistrerAction("ANNONCE_CREEE:" + saved.getId(), null, resume(saved));
        return toDto(saved);
    }

    @Transactional
    public AnnonceDto modifier(Long id, AnnonceRequest request) {
        Annonce annonce = charger(id);
        String ancienneValeur = resume(annonce);
        appliquer(annonce, request, false);
        Annonce saved = repository.save(annonce);
        auditService.enregistrerAction("ANNONCE_MODIFIEE:" + id, ancienneValeur, resume(saved));
        return toDto(saved);
    }

    @Transactional
    public void supprimer(Long id) {
        Annonce annonce = charger(id);
        String ancienneValeur = resume(annonce);
        repository.delete(annonce);
        auditService.enregistrerAction("ANNONCE_SUPPRIMEE:" + id, ancienneValeur, null);
    }

    private void appliquer(Annonce annonce, AnnonceRequest request, boolean creation) {
        LocalDateTime publication = request.datePublication();
        if (publication == null && creation) {
            publication = LocalDateTime.now();
        }
        if (publication == null && request.datePublication() == null && !creation) {
            publication = annonce.getDatePublication();
        }
        if (publication == null) {
            throw erreur("La date de publication est obligatoire.");
        }
        LocalDateTime expiration = request.dateExpiration();
        if (expiration != null && !expiration.isAfter(publication)) {
            throw erreur("La date d'expiration doit être postérieure à la date de publication.");
        }
        annonce.setTitre(request.titre().trim());
        annonce.setContenu(request.contenu().trim());
        annonce.setDatePublication(publication);
        annonce.setDateExpiration(expiration);
        annonce.setCible(request.cible() == null ? CibleAnnonce.TOUS : request.cible());
        annonce.setStatut(publication.isAfter(LocalDateTime.now()) ? "BROUILLON" : "PUBLIEE");
    }

    private boolean cibleAutorisee(Annonce annonce, Role role) {
        CibleAnnonce cible = annonce.getCible() == null ? CibleAnnonce.TOUS : annonce.getCible();
        return cible == CibleAnnonce.TOUS || cible.name().equals(role.name());
    }

    private Annonce charger(Long id) {
        return repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Annonce introuvable."));
    }

    private Utilisateur utilisateurCourant() {
        var authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Administrateur introuvable.");
        }
        return utilisateurRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Administrateur introuvable."));
    }

    private AnnonceDto toDto(Annonce annonce) {
        return new AnnonceDto(annonce.getId(), annonce.getTitre(), annonce.getContenu(),
            annonce.getDatePublication(), annonce.getDateExpiration(),
            annonce.getAdministrateur().getPrenom() + " " + annonce.getAdministrateur().getNom(),
            annonce.getCible() == null ? CibleAnnonce.TOUS : annonce.getCible());
    }

    private String resume(Annonce annonce) {
        return "TITRE=" + annonce.getTitre() + ";CIBLE=" + annonce.getCible()
            + ";PUBLICATION=" + annonce.getDatePublication() + ";EXPIRATION=" + annonce.getDateExpiration();
    }

    private ResponseStatusException erreur(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
