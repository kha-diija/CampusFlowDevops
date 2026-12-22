package com.example.campusflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.example.campusflow.dto.AnnonceDto;
import com.example.campusflow.entity.Administrateur;
import com.example.campusflow.entity.Annonce;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.enums.CibleAnnonce;
import com.example.campusflow.enums.Role;
import com.example.campusflow.repository.AnnonceRepository;
import com.example.campusflow.repository.UtilisateurRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AnnonceServiceTest {

    @Mock AnnonceRepository annonceRepository;
    @Mock UtilisateurRepository utilisateurRepository;
    @Mock AuditService auditService;
    @InjectMocks AnnonceService service;

    @Test
    void neRetourneAUnEtudiantQueLesAnnoncesTousOuEtudiant() {
        Administrateur admin = new Administrateur();
        admin.setPrenom("Admin");
        admin.setNom("Test");
        Annonce tous = annonce(1L, CibleAnnonce.TOUS, admin);
        Annonce etudiant = annonce(2L, CibleAnnonce.ETUDIANT, admin);
        Annonce prof = annonce(3L, CibleAnnonce.PROF, admin);
        when(annonceRepository.findByDatePublicationLessThanEqualAndDateExpirationIsNullOrderByDatePublicationDesc(any()))
            .thenReturn(List.of(tous, etudiant, prof));
        when(annonceRepository.findByDatePublicationLessThanEqualAndDateExpirationAfterOrderByDatePublicationDesc(any(), any()))
            .thenReturn(List.of());
        Etudiant user = new Etudiant();
        user.setRole(Role.ETUDIANT);

        List<AnnonceDto> result = service.listerPubliees(user, null);

        assertEquals(2, result.size());
        assertEquals(List.of("Tous", "Etudiants"), result.stream().map(AnnonceDto::titre).toList());
    }

    private Annonce annonce(Long id, CibleAnnonce cible, Administrateur admin) {
        Annonce annonce = new Annonce();
        annonce.setId(id);
        annonce.setTitre(cible == CibleAnnonce.TOUS ? "Tous" : "Etudiants");
        annonce.setContenu("Contenu");
        annonce.setCible(cible);
        annonce.setDatePublication(LocalDateTime.now().minusHours(1));
        annonce.setAdministrateur(admin);
        return annonce;
    }
}
