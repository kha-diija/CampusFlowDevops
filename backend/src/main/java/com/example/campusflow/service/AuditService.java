package com.example.campusflow.service;

import com.example.campusflow.entity.Historique;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.repository.HistoriqueRepository;
import com.example.campusflow.repository.UtilisateurRepository;
import java.time.LocalDateTime;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final HistoriqueRepository historiqueRepository;
    private final UtilisateurRepository utilisateurRepository;

    @Transactional
    public Historique enregistrerAction(String action, String ancienneValeur, String nouvelleValeur) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null
            || "anonymousUser".equals(authentication.getName())) {
            return null;
        }
        return utilisateurRepository.findByEmail(authentication.getName())
            .map(utilisateur -> enregistrer(utilisateur, action, ancienneValeur, nouvelleValeur))
            .orElse(null);
    }

    @Transactional
    public Historique enregistrer(Utilisateur utilisateur, String action, String ancienneValeur, String nouvelleValeur) {
        if (utilisateur == null) {
            return null;
        }
        Historique historique = new Historique();
        historique.setUtilisateur(utilisateur);
        historique.setAction(action);
        historique.setAncienneValeur(tronquer(ancienneValeur));
        historique.setNouvelleValeur(tronquer(nouvelleValeur));
        historique.setDateAction(LocalDateTime.now());
        return historiqueRepository.save(historique);
    }

    private String tronquer(String valeur) {
        if (valeur == null || valeur.length() <= 4000) {
            return valeur;
        }
        return valeur.substring(0, 3997) + "...";
    }
}
