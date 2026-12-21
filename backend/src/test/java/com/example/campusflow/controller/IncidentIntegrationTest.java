package com.example.campusflow.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.entity.Classe;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.enums.Role;
import com.example.campusflow.repository.IncidentRepository;
import com.example.campusflow.repository.ClasseRepository;
import com.example.campusflow.repository.SalleRepository;
import com.example.campusflow.repository.UtilisateurRepository;
import com.example.campusflow.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class IncidentIntegrationTest {
    @Autowired WebApplicationContext context;
    @Autowired UtilisateurRepository utilisateurRepository;
    @Autowired SalleRepository salleRepository;
    @Autowired IncidentRepository incidentRepository;
    @Autowired ClasseRepository classeRepository;
    @Autowired JwtService jwtService;
    MockMvc mockMvc;
    Salle salle;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity()).build();
        salle = new Salle(); salle.setNom("Incident Test A-101"); salle.setCapacite(35); salle.setDisponible(true);
        salle = salleRepository.save(salle);
        createStudent("incident.a@test.edu", "CNE-INC-A");
        createStudent("incident.b@test.edu", "CNE-INC-B");
    }

    @Test
    @WithMockUser(username = "incident.a@test.edu", roles = "ETUDIANT")
    void utilisateurAuthentifieCreeEtConsulteSonIncidentNouveau() throws Exception {
        mockMvc.perform(post("/incidents").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"salleId\":" + salle.getId() + ",\"description\":\"Une fenêtre est cassée\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("NOUVEAU"))
                .andExpect(jsonPath("$.bloquant").value(false))
                .andExpect(jsonPath("$.salleId").value(salle.getId()))
                .andExpect(jsonPath("$.dateSignalement").isNotEmpty());

        mockMvc.perform(get("/incidents/mes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].description").value("Une fenêtre est cassée"));
        org.junit.jupiter.api.Assertions.assertEquals(1, incidentRepository.count());
    }

    @Test
    @WithMockUser(username = "incident.a@test.edu", roles = "ETUDIANT")
    void descriptionVideOuSalleInexistanteSontRefusees() throws Exception {
        mockMvc.perform(post("/incidents").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"salleId\":" + salle.getId() + ",\"description\":\"  \"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/incidents").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"salleId\":999999,\"description\":\"Porte cassée\"}"))
                .andExpect(status().isNotFound());
        org.junit.jupiter.api.Assertions.assertEquals(0, incidentRepository.count());
    }

    @Test
    @WithMockUser(username = "incident.b@test.edu", roles = "ETUDIANT")
    void utilisateurNePeutPasConsulterIncidentDUnAutre() throws Exception {
        Etudiant owner = (Etudiant) utilisateurRepository.findByEmail("incident.a@test.edu").orElseThrow();
        com.example.campusflow.entity.Incident incident = new com.example.campusflow.entity.Incident();
        incident.setDescription("Porte cassée");
        incident.setDateSignalement(java.time.LocalDateTime.now());
        incident.setStatut(com.example.campusflow.enums.StatutIncident.NOUVEAU);
        incident.setBloquant(false);
        incident.setUtilisateur(owner);
        incident.setSalle(salle);
        incident = incidentRepository.save(incident);

        mockMvc.perform(get("/incidents/" + incident.getId())).andExpect(status().isForbidden());
    }

    @Test
    void bearerJwtValideAccedeAuCompteurDeNotifications() throws Exception {
        String token = jwtService.generateToken("incident.a@test.edu", 1L, Role.ETUDIANT.name());
        mockMvc.perform(get("/notifications/non-lues").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nonLues").value(0));
    }

    @Test
    void bearerJwtValideEtudiantAccedeAuDashboardEtudiant() throws Exception {
        Etudiant student = (Etudiant) utilisateurRepository.findByEmail("incident.a@test.edu").orElseThrow();
        String token = jwtService.generateToken(student.getEmail(), student.getId(), Role.ETUDIANT.name());

        mockMvc.perform(get("/dashboard/etudiant").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reservationsEnAttente").value(0));
    }

    @Test
    void bearerJwtEtudiantSansResponsabiliteEstRefuse() throws Exception {
        Etudiant student = new Etudiant();
        student.setNom("Sans"); student.setPrenom("Responsabilité"); student.setEmail("sans.responsabilite@test.edu");
        student.setMotDePasse("test-hash"); student.setCne("CNE-SANS-RESP"); student.setRole(Role.ETUDIANT);
        student = utilisateurRepository.save(student);
        String token = jwtService.generateToken(student.getEmail(), student.getId(), Role.ETUDIANT.name());

        mockMvc.perform(get("/notifications/non-lues").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    private void createStudent(String email, String cne) {
        Etudiant student = new Etudiant();
        student.setNom("Incident"); student.setPrenom("Test"); student.setEmail(email);
        student.setMotDePasse("test-hash"); student.setCne(cne); student.setRole(Role.ETUDIANT);
        student.setResponsableClasse(true);
        Classe classe = new Classe(); classe.setNom("Classe " + cne); classe.setNiveau("1"); classe.setFiliere("Test");
        student.setClasses(List.of(classeRepository.save(classe)));
        utilisateurRepository.save(student);
    }
}
