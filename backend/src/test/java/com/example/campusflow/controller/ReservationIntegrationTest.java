package com.example.campusflow.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.campusflow.entity.CreneauCours;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.entity.IndisponibiliteSalle;
import com.example.campusflow.entity.Personnel;
import com.example.campusflow.entity.Reservation;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.enums.Role;
import com.example.campusflow.enums.StatutReservation;
import com.example.campusflow.enums.TypeSalle;
import com.example.campusflow.repository.CreneauCoursRepository;
import com.example.campusflow.repository.IndisponibiliteSalleRepository;
import com.example.campusflow.repository.ReservationRepository;
import com.example.campusflow.repository.SalleRepository;
import com.example.campusflow.repository.UtilisateurRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * Tests d'intégration du module réservation (RG-BOOK-01 à 10) : vraies routes HTTP, vraie sécurité,
 * base H2 en mémoire. Chaque test est annulé à la fin (@Transactional) : la base reste propre.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ReservationIntegrationTest {

    private static final String ETU_A = "etu.a@test.ma";
    private static final String ETU_B = "etu.b@test.ma";
    private static final String AUTRE_ROLE = "autre.role@test.ma";

    @Autowired
    private WebApplicationContext webApplicationContext;
    @Autowired
    private UtilisateurRepository utilisateurRepository;
    @Autowired
    private SalleRepository salleRepository;
    @Autowired
    private CreneauCoursRepository creneauCoursRepository;
    @Autowired
    private IndisponibiliteSalleRepository indisponibiliteRepository;
    @Autowired
    private ReservationRepository reservationRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private EntityManager entityManager;

    private MockMvc mockMvc;
    private Etudiant etudiantA;
    private Etudiant etudiantB;
    private Salle salle;
    private final LocalDate demain = LocalDate.now().plusDays(1);

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        etudiantA = creerEtudiant(ETU_A, "CNE-RES-A");
        etudiantB = creerEtudiant(ETU_B, "CNE-RES-B");
        salle = creerSalle("Salle Test Reservation");
    }

    // =============== Méthodes utilitaires ===============

    private Etudiant creerEtudiant(String email, String cne) {
        Etudiant e = new Etudiant();
        e.setNom("Test");
        e.setPrenom("Etudiant");
        e.setEmail(email);
        e.setMotDePasse(passwordEncoder.encode("Secret@123"));
        e.setCne(cne);
        e.setFiliere("Informatique");
        e.setRole(Role.ETUDIANT);
        return utilisateurRepository.save(e);
    }

    private Personnel creerPersonnel(String email, Role role, String matricule) {
        Personnel p = new Personnel();
        p.setNom("Test");
        p.setPrenom("Personnel");
        p.setEmail(email);
        p.setMotDePasse(passwordEncoder.encode("Secret@123"));
        p.setMatricule(matricule);
        p.setRole(role);
        p.setAutorisePublication(true);
        return (Personnel) utilisateurRepository.save(p);
    }

    private Salle creerSalle(String nom) {
        Salle s = new Salle();
        s.setNom(nom);
        s.setBatiment("T");
        s.setCapacite(30);
        s.setType(TypeSalle.SALLE_COURS);
        return salleRepository.save(s);
    }

    private void creerCours(Salle s, LocalDate jour, String debut, String fin) {
        CreneauCours c = new CreneauCours();
        c.setDate(jour);
        c.setHeureDebut(LocalTime.parse(debut));
        c.setHeureFin(LocalTime.parse(fin));
        c.setGroupe("GI5");
        c.setMatiere("Java");
        c.setSalle(s);
        creneauCoursRepository.save(c);
    }

    private Reservation creerReservationEnBase(Utilisateur u, Salle s, LocalDate jour,
                                               String debut, String fin, StatutReservation statut) {
        Reservation r = new Reservation();
        r.setSalle(s);
        r.setUtilisateur(u);
        r.setDateDebut(jour.atTime(LocalTime.parse(debut)));
        r.setDateFin(jour.atTime(LocalTime.parse(fin)));
        r.setMotif("Révision");
        r.setStatut(statut);
        return reservationRepository.save(r);
    }

    private String json(Long salleId, LocalDate date, String debut, String fin) {
        return "{\"salleId\":" + salleId + ",\"date\":\"" + date + "\",\"heureDebut\":\"" + debut
                + "\",\"heureFin\":\"" + fin + "\",\"motif\":\"Révision projet\"}";
    }

    private String json(String debut, String fin) {
        return json(salle.getId(), demain, debut, fin);
    }

    /** Corps valide auquel on retire un champ, pour tester les champs obligatoires. */
    private String corpsSans(String champOmis) {
        List<String> champs = new ArrayList<>();
        if (!"salleId".equals(champOmis)) champs.add("\"salleId\":" + salle.getId());
        if (!"date".equals(champOmis)) champs.add("\"date\":\"" + demain + "\"");
        if (!"heureDebut".equals(champOmis)) champs.add("\"heureDebut\":\"08:00\"");
        if (!"heureFin".equals(champOmis)) champs.add("\"heureFin\":\"10:00\"");
        if (!"motif".equals(champOmis)) champs.add("\"motif\":\"Révision\"");
        return "{" + String.join(",", champs) + "}";
    }

    private ResultActions poster(String body) throws Exception {
        return mockMvc.perform(post("/reservations").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    // =============== Authentification et permissions (RG-BOOK-01, 10) ===============

    @Test
    @DisplayName("Sans token : 401")
    void sans_authentification_401() throws Exception {
        poster(json("08:00", "10:00")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/reservations/mes")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("RG-BOOK-01 : un étudiant réserve une salle libre (201) et la réservation est enregistrée")
    void RG_BOOK_01_etudiant_reserve() throws Exception {
        poster(json("08:00", "10:00"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("CONFIRMEE"))
                .andExpect(jsonPath("$.salleId").value(salle.getId()))
                .andExpect(jsonPath("$.heureDebut").value("08:00:00"))
                .andExpect(jsonPath("$.reference").value(org.hamcrest.Matchers.startsWith("RES-")));

        assertEquals(1, reservationRepository.findByUtilisateurId(etudiantA.getId()).size());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class,
            names = {"PERSONNEL", "PERSONNEL_HABILITE", "GESTIONNAIRE_EMPLOI_DU_TEMPS"})
    @WithMockUser(username = AUTRE_ROLE, roles = "PERSONNEL")
    @DisplayName("RG-BOOK-01 : les autres rôles ne peuvent pas réserver (403)")
    void RG_BOOK_01_autres_roles_refuses(Role role) throws Exception {
        creerPersonnel(AUTRE_ROLE, role, "MAT-RES-" + role.ordinal());

        poster(json("08:00", "10:00")).andExpect(status().isForbidden());

        assertTrue(reservationRepository.findAll().isEmpty());
    }

    @Test
    @WithMockUser(username = "faux.etu@test.ma", roles = "ETUDIANT")
    @DisplayName("RG-BOOK-10 : le rôle vient de la base, pas du token (faux rôle ETUDIANT -> 403)")
    void RG_BOOK_10_le_role_de_la_base_prime() throws Exception {
        creerPersonnel("faux.etu@test.ma", Role.PERSONNEL, "MAT-RES-FAUX");

        poster(json("08:00", "10:00")).andExpect(status().isForbidden());
    }

    // =============== Données (RG-BOOK-04, 05) ===============

    @ParameterizedTest
    @ValueSource(strings = {"salleId", "date", "heureDebut", "heureFin", "motif"})
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("RG-BOOK-04 : un champ obligatoire manquant -> 400")
    void RG_BOOK_04_champ_manquant(String champOmis) throws Exception {
        poster(corpsSans(champOmis)).andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("RG-BOOK-04 : un motif vide -> 400")
    void RG_BOOK_04_motif_vide() throws Exception {
        String body = "{\"salleId\":" + salle.getId() + ",\"date\":\"" + demain
                + "\",\"heureDebut\":\"08:00\",\"heureFin\":\"10:00\",\"motif\":\"   \"}";
        poster(body).andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("Format d'heure invalide -> 400")
    void format_heure_invalide() throws Exception {
        poster(json("25:99", "10:00")).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @CsvSource({"10:00,08:00", "10:00,10:00"})
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("RG-BOOK-05 : fin avant ou égale au début -> 400")
    void RG_BOOK_05_heures_incoherentes(String debut, String fin) throws Exception {
        poster(json(debut, fin)).andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("Salle inexistante -> 404")
    void salle_inexistante() throws Exception {
        poster(json(999999L, demain, "08:00", "10:00")).andExpect(status().isNotFound());
    }

    // =============== Disponibilité (RG-BOOK-06, 07, 08, 09) ===============

    @ParameterizedTest
    @CsvSource({
            "07:00,09:00,409",   // chevauche le début du cours
            "09:00,11:00,409",   // chevauche la fin du cours
            "08:30,09:30,409",   // incluse dans le cours
            "07:00,11:00,409",   // englobe le cours
            "08:00,10:00,409",   // identique au cours
            "06:00,08:00,201",   // finit exactement quand le cours commence : autorisé
            "10:00,12:00,201"    // commence exactement quand le cours finit : autorisé
    })
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("RG-BOOK-07 : cours 08:00-10:00, cas limites de chevauchement")
    void RG_BOOK_07_chevauchement_avec_un_cours(String debut, String fin, int statutAttendu) throws Exception {
        creerCours(salle, demain, "08:00", "10:00");

        poster(json(debut, fin)).andExpect(status().is(statutAttendu));
    }

    @ParameterizedTest
    @CsvSource({
            "13:00,15:00,409",
            "15:00,17:00,409",
            "14:30,15:30,409",
            "13:00,17:00,409",
            "14:00,16:00,409",
            "12:00,14:00,201",
            "16:00,18:00,201"
    })
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("RG-BOOK-08 : réservation confirmée 14:00-16:00, cas limites de chevauchement")
    void RG_BOOK_08_chevauchement_avec_une_reservation(String debut, String fin, int statutAttendu)
            throws Exception {
        creerReservationEnBase(etudiantB, salle, demain, "14:00", "16:00", StatutReservation.CONFIRMEE);

        poster(json(debut, fin)).andExpect(status().is(statutAttendu));
    }

    @Test
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("RG-BOOK-08 : même créneau dans une autre salle -> accepté")
    void RG_BOOK_08_autre_salle_est_libre() throws Exception {
        creerReservationEnBase(etudiantB, salle, demain, "14:00", "16:00", StatutReservation.CONFIRMEE);
        Salle autre = creerSalle("Salle Test Reservation 2");

        poster(json(autre.getId(), demain, "14:00", "16:00")).andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("RG-BOOK-08 : même salle et mêmes heures un autre jour -> accepté")
    void RG_BOOK_08_autre_jour_est_libre() throws Exception {
        creerReservationEnBase(etudiantB, salle, demain, "14:00", "16:00", StatutReservation.CONFIRMEE);

        poster(json(salle.getId(), demain.plusDays(1), "14:00", "16:00")).andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("RG-BOOK-09 : salle indisponible -> 409 avec un message ; indisponibilité levée -> accepté")
    void RG_BOOK_09_salle_indisponible() throws Exception {
        Personnel createur = creerPersonnel("habilite.res@test.ma", Role.PERSONNEL_HABILITE, "MAT-RES-H");
        IndisponibiliteSalle indispo = new IndisponibiliteSalle();
        indispo.setSalle(salle);
        indispo.setCreateur(createur);
        indispo.setDateDebut(demain.atTime(9, 0));
        indispo.setDateFin(demain.atTime(12, 0));
        indispo.setMotif("Fuite d'eau");
        indispo.setActive(true);
        indispo = indisponibiliteRepository.save(indispo);

        poster(json("10:00", "11:00"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("La salle est indisponible sur cette période."));

        indispo.setActive(false);
        indisponibiliteRepository.save(indispo);

        poster(json("10:00", "11:00")).andExpect(status().isCreated());
    }

    // =============== Consultation (RG-BOOK-02) ===============

    @Test
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("RG-BOOK-02 : un étudiant ne voit que ses propres réservations")
    void RG_BOOK_02_mes_reservations() throws Exception {
        creerReservationEnBase(etudiantA, salle, demain, "08:00", "10:00", StatutReservation.CONFIRMEE);
        creerReservationEnBase(etudiantB, salle, demain, "14:00", "16:00", StatutReservation.CONFIRMEE);

        mockMvc.perform(get("/reservations/mes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].heureDebut").value("08:00:00"));
    }

    @Test
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("RG-BOOK-02 : aucune réservation -> liste vide (200)")
    void RG_BOOK_02_liste_vide() throws Exception {
        mockMvc.perform(get("/reservations/mes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // =============== Annulation (RG-BOOK-03) ===============

    @Test
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("RG-BOOK-03 : annulation de sa réservation -> ANNULEE, enregistrée en base")
    void RG_BOOK_03_annuler_sa_reservation() throws Exception {
        Reservation r = creerReservationEnBase(etudiantA, salle, demain, "08:00", "10:00",
                StatutReservation.CONFIRMEE);

        mockMvc.perform(patch("/reservations/" + r.getId() + "/annuler"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ANNULEE"));

        // On force l'écriture en base puis on relit : prouve que la modification est bien persistée
        entityManager.flush();
        entityManager.clear();
        assertEquals(StatutReservation.ANNULEE,
                reservationRepository.findById(r.getId()).orElseThrow().getStatut());
    }

    @Test
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("RG-BOOK-03 : annuler la réservation d'un autre étudiant -> 403, rien ne change")
    void RG_BOOK_03_annuler_celle_d_un_autre() throws Exception {
        Reservation r = creerReservationEnBase(etudiantB, salle, demain, "08:00", "10:00",
                StatutReservation.CONFIRMEE);

        mockMvc.perform(patch("/reservations/" + r.getId() + "/annuler"))
                .andExpect(status().isForbidden());

        entityManager.flush();
        entityManager.clear();
        assertEquals(StatutReservation.CONFIRMEE,
                reservationRepository.findById(r.getId()).orElseThrow().getStatut());
    }

    @Test
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("Annuler une réservation inexistante -> 404")
    void annuler_inexistante() throws Exception {
        mockMvc.perform(patch("/reservations/999999/annuler")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("Annuler deux fois la même réservation -> 400")
    void annuler_deux_fois() throws Exception {
        Reservation r = creerReservationEnBase(etudiantA, salle, demain, "08:00", "10:00",
                StatutReservation.CONFIRMEE);

        mockMvc.perform(patch("/reservations/" + r.getId() + "/annuler")).andExpect(status().isOk());
        mockMvc.perform(patch("/reservations/" + r.getId() + "/annuler")).andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("Une réservation annulée libère le créneau : on peut le réserver à nouveau")
    void reservation_annulee_libere_le_creneau() throws Exception {
        String body = poster(json("08:00", "10:00"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        Number id = JsonPath.read(body, "$.id");

        poster(json("08:00", "10:00")).andExpect(status().isConflict());

        mockMvc.perform(patch("/reservations/" + id + "/annuler")).andExpect(status().isOk());

        poster(json("08:00", "10:00")).andExpect(status().isCreated());
    }

    // =============== Messages d'erreur ===============

    @Test
    @WithMockUser(username = ETU_A, roles = "ETUDIANT")
    @DisplayName("Les erreurs ne contiennent ni stack trace ni détail technique")
    void erreur_sans_details_techniques() throws Exception {
        poster(json(999999L, demain, "08:00", "10:00"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Salle introuvable."))
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.exception").doesNotExist());
    }
}