package com.example.campusflow.service;

import com.example.campusflow.dto.EquipementResponse;
import com.example.campusflow.dto.SalleRequest;
import com.example.campusflow.dto.SalleResponse;
import com.example.campusflow.entity.Equipement;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.enums.StatutIncident;
import com.example.campusflow.enums.StatutReservation;
import com.example.campusflow.repository.EquipementRepository;
import com.example.campusflow.repository.IncidentRepository;
import com.example.campusflow.repository.ReservationRepository;
import com.example.campusflow.repository.SalleRepository;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AdminSalleService {

    private final SalleRepository salleRepository;
    private final EquipementRepository equipementRepository;
    private final IncidentRepository incidentRepository;
    private final ReservationRepository reservationRepository;

    @Transactional(readOnly = true)
    public List<SalleResponse> findAll() {
        return salleRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SalleResponse findById(Long id) {
        return toResponse(findSalle(id));
    }

    @Transactional
    public SalleResponse create(SalleRequest request) {
        Salle salle = new Salle();
        apply(salle, request);
        return toResponse(salleRepository.save(salle));
    }

    @Transactional
    public SalleResponse update(Long id, SalleRequest request) {
        Salle salle = findSalle(id);
        apply(salle, request);
        return toResponse(salleRepository.save(salle));
    }

    @Transactional
    public void delete(Long id) {
        Salle salle = findSalle(id);

        boolean activeReservation = reservationRepository.existsBySalleIdAndStatutIn(
            id, List.of(StatutReservation.EN_ATTENTE, StatutReservation.ACCEPTEE));
        if (activeReservation) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Cette salle ne peut pas être supprimée car elle possède une réservation active.");
        }

        salleRepository.delete(salle);
    }

    private Salle findSalle(Long id) {
        return salleRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Salle introuvable."));
    }

    private void apply(Salle salle, SalleRequest request) {
        if (request.capacite() == null || request.capacite() < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La capacité doit être supérieure à zéro.");
        }

        salle.setNom(request.nom().trim());
        salle.setCapacite(request.capacite());
        salle.setLocalisation(request.localisation());
        salle.setDisponible(Boolean.TRUE.equals(request.disponible()));

        List<Equipement> equipments = new ArrayList<>();
        if (request.equipementIds() != null) {
            for (Long equipmentId : request.equipementIds()) {
                Equipement equipment = equipementRepository.findById(equipmentId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Équipement introuvable : " + equipmentId));
                equipments.add(equipment);
            }
        }
        salle.setEquipementListe(equipments);
    }

    private SalleResponse toResponse(Salle salle) {
        boolean unresolvedIncident = incidentRepository.existsBySalleIdAndStatutNot(
            salle.getId(), StatutIncident.RESOLU);
        boolean effectiveAvailable = Boolean.TRUE.equals(salle.getDisponible()) && !unresolvedIncident;

        List<EquipementResponse> equipments = salle.getEquipementListe().stream()
            .map(equipment -> new EquipementResponse(equipment.getId(), equipment.getNom(), equipment.getDescription()))
            .toList();

        return new SalleResponse(
            salle.getId(), salle.getNom(), salle.getCapacite(), salle.getLocalisation(),
            effectiveAvailable, Boolean.TRUE.equals(salle.getDisponible()), equipments);
    }
}
