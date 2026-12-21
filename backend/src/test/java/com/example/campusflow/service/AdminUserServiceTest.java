package com.example.campusflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.campusflow.dto.CreateUserRequest;
import com.example.campusflow.dto.ResetPasswordRequest;
import com.example.campusflow.entity.Administrateur;
import com.example.campusflow.entity.Classe;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.enums.Role;
import com.example.campusflow.exception.ChampInvalideException;
import com.example.campusflow.repository.ClasseRepository;
import com.example.campusflow.repository.ClubAssociationRepository;
import com.example.campusflow.repository.EnseignantRepository;
import com.example.campusflow.repository.EtudiantRepository;
import com.example.campusflow.repository.UtilisateurRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {
    @Mock UtilisateurRepository utilisateurRepository;
    @Mock EtudiantRepository etudiantRepository;
    @Mock EnseignantRepository enseignantRepository;
    @Mock ClasseRepository classeRepository;
    @Mock ClubAssociationRepository clubRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AuditService auditService;
    @InjectMocks AdminUserService service;

    private Classe classe;

    @BeforeEach
    void setUp() {
        classe = new Classe();
        classe.setId(1L);
        classe.setNom("GI-1");
    }

    private Etudiant etudiant(long id, String prenom, String nom) {
        Etudiant etudiant = new Etudiant();
        etudiant.setId(id);
        etudiant.setPrenom(prenom);
        etudiant.setNom(nom);
        return etudiant;
    }

    private CreateUserRequest responsableDeClasse() {
        return new CreateUserRequest("Alami", "Sara", "sara@campusflow.ma", "motdepasse1", Role.ETUDIANT,
                null, "E100", true, List.of(1L), null);
    }

    @Test
    void uneClasseNePeutPasAvoirPlusDeDeuxResponsables() {
        when(utilisateurRepository.existsByEmail("sara@campusflow.ma")).thenReturn(false);
        when(etudiantRepository.existsByCneIgnoreCase("E100")).thenReturn(false);
        when(classeRepository.findAllByIdInForUpdate(List.of(1L))).thenReturn(List.of(classe));
        when(etudiantRepository.findResponsablesActifsDeClasse(1L, -1L))
                .thenReturn(List.of(etudiant(10L, "Omar", "Idrissi"), etudiant(11L, "Lina", "Berrada")));

        ChampInvalideException error = assertThrows(ChampInvalideException.class,
                () -> service.create(responsableDeClasse()));

        assertEquals("classeIds", error.getChamp());
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(utilisateurRepository, never()).save(any());
    }

    @Test
    void unDeuxiemeResponsableEstAccepte() {
        when(utilisateurRepository.existsByEmail("sara@campusflow.ma")).thenReturn(false);
        when(etudiantRepository.existsByCneIgnoreCase("E100")).thenReturn(false);
        when(classeRepository.findAllByIdInForUpdate(List.of(1L))).thenReturn(List.of(classe));
        when(etudiantRepository.findResponsablesActifsDeClasse(1L, -1L))
                .thenReturn(List.of(etudiant(10L, "Omar", "Idrissi")));
        when(utilisateurRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertNotNull(service.create(responsableDeClasse()));
    }

    @Test
    void unCneDejaUtiliseEstSignaleSurLeChampCne() {
        when(utilisateurRepository.existsByEmail("sara@campusflow.ma")).thenReturn(false);
        when(etudiantRepository.existsByCneIgnoreCase("E100")).thenReturn(true);

        ChampInvalideException error = assertThrows(ChampInvalideException.class,
                () -> service.create(responsableDeClasse()));

        assertEquals("cne", error.getChamp());
    }

    @Test
    void uneAdresseEmailDejaUtiliseeEstSignaleeSurLeChampEmail() {
        when(utilisateurRepository.existsByEmail("sara@campusflow.ma")).thenReturn(true);

        ChampInvalideException error = assertThrows(ChampInvalideException.class,
                () -> service.create(responsableDeClasse()));

        assertEquals("email", error.getChamp());
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    }

    @Test
    void reactiverUnResponsableNePeutPasDepasserDeuxResponsablesActifs() {
        Etudiant inactif = etudiant(20L, "Hana", "Tazi");
        inactif.setResponsableClasse(true);
        inactif.setActif(false);
        inactif.setClasses(new ArrayList<>(List.of(classe)));
        Administrateur admin = new Administrateur();
        admin.setId(1L);
        admin.setRole(Role.ADMIN);
        when(utilisateurRepository.findById(20L)).thenReturn(Optional.of(inactif));
        when(classeRepository.findAllByIdInForUpdate(List.of(1L))).thenReturn(List.of(classe));
        when(etudiantRepository.findResponsablesActifsDeClasse(1L, 20L))
                .thenReturn(List.of(etudiant(10L, "Omar", "Idrissi"), etudiant(11L, "Lina", "Berrada")));

        ChampInvalideException error = assertThrows(ChampInvalideException.class,
                () -> service.setStatus(20L, true, admin));

        assertEquals("classeIds", error.getChamp());
        verify(utilisateurRepository, never()).save(any());
    }

    @Test
    void unAdminNePeutPasDesactiverUnAutreAdmin() {
        Administrateur acteur = new Administrateur();
        acteur.setId(1L);
        acteur.setRole(Role.ADMIN);
        Administrateur cible = new Administrateur();
        cible.setId(2L);
        cible.setRole(Role.ADMIN);
        cible.setActif(true);
        when(utilisateurRepository.findById(2L)).thenReturn(Optional.of(cible));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.setStatus(2L, false, acteur));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }

    @Test
    void unAdminNePeutPasChangerLeMotDePasseDUnAutreAdmin() {
        Administrateur acteur = new Administrateur();
        acteur.setId(1L);
        acteur.setRole(Role.ADMIN);
        Administrateur cible = new Administrateur();
        cible.setId(2L);
        cible.setRole(Role.ADMIN);
        when(utilisateurRepository.findById(2L)).thenReturn(Optional.of(cible));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.resetPassword(2L, new ResetPasswordRequest("nouveau-mdp-1"), acteur));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(utilisateurRepository, never()).save(any());
    }

    @Test
    void leDernierAdministrateurActifNePeutPasSeDesactiver() {
        Administrateur admin = new Administrateur();
        admin.setId(1L);
        admin.setRole(Role.ADMIN);
        admin.setActif(true);
        when(utilisateurRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(utilisateurRepository.countByRoleAndActifTrue(Role.ADMIN)).thenReturn(1L);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.setStatus(1L, false, admin));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    }
}
