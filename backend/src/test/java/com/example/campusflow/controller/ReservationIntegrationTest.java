package com.example.campusflow.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
class ReservationIntegrationTest {
    @Autowired WebApplicationContext context;
    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity()).build();
    }

    @Test
    @WithMockUser(username = "student@test.edu", roles = "ETUDIANT")
    void etudiantNePeutPasListerToutesLesReservationsAdmin() throws Exception {
        mockMvc.perform(get("/admin/reservations")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "prof@test.edu", roles = "PROF")
    void professeurNePeutPasPrendreUneDecisionAdministrative() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/admin/reservations/1/accepter"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "student@test.edu", roles = "ETUDIANT")
    void utilisateurNonAdminNePeutPasModifierUnIncident() throws Exception {
        mockMvc.perform(patch("/admin/incidents/1/statut")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"statut\":\"EN_COURS\",\"bloquant\":true}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "prof@test.edu", roles = "PROF")
    void utilisateurNonAdminNePeutPasConsulterLaFileIncidentsAdmin() throws Exception {
        mockMvc.perform(get("/admin/incidents")).andExpect(status().isForbidden());
    }
}
