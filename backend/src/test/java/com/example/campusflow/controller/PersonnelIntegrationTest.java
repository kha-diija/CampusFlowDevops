package com.example.campusflow.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.example.campusflow.enums.Role;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PersonnelIntegrationTest {
    @Test
    void leModeleDeSecuriteConserveExactementLesTroisRolesUml() {
        assertEquals(Set.of("ADMIN", "PROF", "ETUDIANT"),
                java.util.Arrays.stream(Role.values()).map(Enum::name).collect(java.util.stream.Collectors.toSet()));
    }
}
