package com.example.campusflow.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.enums.Role;
import com.example.campusflow.repository.EtudiantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AdminClubIntegrationTest {

    @Autowired WebApplicationContext context;
    MockMvc mockMvc;
    @Autowired EtudiantRepository etudiantRepository;
    private Etudiant president;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .apply(SecurityMockMvcConfigurers.springSecurity()).build();
        president = new Etudiant();
        president.setNom("Club");
        president.setPrenom("President");
        president.setEmail("club-president@test.edu");
        president.setMotDePasse("test-hash");
        president.setCne("CNE-CLUB-PRES");
        president.setRole(Role.ETUDIANT);
        president = etudiantRepository.save(president);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminPeutCreerModifierEtConsulterHistoriqueDePresidence() throws Exception {
        String response = mockMvc.perform(post("/admin/clubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Club Test\",\"description\":\"Description\",\"email\":\"club@test.edu\",\"actif\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.presidentId").value(org.hamcrest.Matchers.nullValue()))
                .andReturn().getResponse().getContentAsString();
        long clubId = Long.parseLong(response.split("\\\"id\\\":")[1].split(",")[0]);

        mockMvc.perform(put("/admin/clubs/" + clubId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Club Test\",\"description\":\"Description modifiée\",\"email\":\"club@test.edu\",\"actif\":true,\"presidentId\":" + president.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.presidentNom").value("President Club"))
                .andExpect(jsonPath("$.historiquePresidents.length()").value(1));

        mockMvc.perform(put("/admin/clubs/" + clubId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Club Test\",\"description\":\"Description modifiée\",\"actif\":true,\"presidentId\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.presidentId").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.historiquePresidents.length()").value(2));

        mockMvc.perform(delete("/admin/clubs/" + clubId)).andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "ETUDIANT")
    void etudiantNePeutPasAdministrerLesClubs() throws Exception {
        mockMvc.perform(post("/admin/clubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Interdit\",\"actif\":true}"))
                .andExpect(status().isForbidden());
    }
}
