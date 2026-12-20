package com.example.campusflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.campusflow.dto.SalleRequest;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.repository.EquipementRepository;
import com.example.campusflow.repository.IncidentRepository;
import com.example.campusflow.repository.ReservationRepository;
import com.example.campusflow.repository.SalleRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AdminSalleIncidentAvailabilityTest {
    @Mock SalleRepository salleRepository;
    @Mock EquipementRepository equipementRepository;
    @Mock IncidentRepository incidentRepository;
    @Mock ReservationRepository reservationRepository;
    @InjectMocks AdminSalleService service;

    @Test
    void incidentBloquantRendLaSalleIndisponibleSansModifierLeDrapeauAdministratif() {
        Salle room = salle();
        when(salleRepository.findById(5L)).thenReturn(Optional.of(room));
        when(incidentRepository.existsBySalleIdAndBloquantTrue(5L)).thenReturn(true);

        var response = service.findById(5L);

        assertFalse(response.disponible());
        assertEquals(true, response.administrativelyAvailable());
    }

    @Test
    void incidentNonBloquantNeRendPasLaSalleIndisponible() {
        Salle room = salle();
        when(salleRepository.findById(5L)).thenReturn(Optional.of(room));
        when(incidentRepository.existsBySalleIdAndBloquantTrue(5L)).thenReturn(false);

        var response = service.findById(5L);

        assertEquals(true, response.disponible());
    }

    @Test
    void uneSalleBloqueeNePeutPasEtreReactiveeAvantLeveeExpliciteDuBlocage() {
        Salle room = salle();
        room.setDisponible(false);
        when(salleRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(room));
        when(incidentRepository.existsBySalleIdAndBloquantTrue(5L)).thenReturn(true);
        SalleRequest request = new SalleRequest("A-101", 30, "A", true, List.of());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.update(5L, request));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(salleRepository, never()).save(room);
    }

    private Salle salle() {
        Salle room = new Salle(); room.setId(5L); room.setNom("A-101"); room.setCapacite(30);
        room.setDisponible(true); room.setEquipementListe(new ArrayList<>()); return room;
    }
}
