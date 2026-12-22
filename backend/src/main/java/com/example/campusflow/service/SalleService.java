// service/SalleService.java
package com.example.campusflow.service;

import com.example.campusflow.dto.SalleDto;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.repository.SalleRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.example.campusflow.dto.OccupationDto;

@Service
@RequiredArgsConstructor
public class SalleService {

    private final SalleRepository salleRepository;
    private final DisponibiliteService disponibiliteService;

    @Transactional(readOnly = true)
    public List<SalleDto> rechercher(String q, String batiment, Integer capaciteMin,
                                     LocalDate date, LocalTime debut, LocalTime fin, boolean seulementLibres) {
        return rechercher(q, batiment, capaciteMin, null, List.of(), date, debut, fin, seulementLibres);
        }

        @Transactional(readOnly = true)
        public List<SalleDto> rechercher(String q, String batiment, Integer capaciteMin, Integer nombreParticipants,
                         List<Long> equipementIds, LocalDate date, LocalTime debut, LocalTime fin,
                         boolean seulementLibres) {
        boolean periode = date != null && debut != null && fin != null;
        if ((date != null || debut != null || fin != null) && !periode) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "La date et les heures de début et de fin sont requises ensemble.");
        }
        if (periode && !fin.isAfter(debut)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "L'heure de fin doit être postérieure à l'heure de début.");
        }
        String needle = q == null ? "" : q.trim().toLowerCase();
        List<Long> equipementsDemandes = equipementIds == null ? List.of() : equipementIds;

        return salleRepository.findAll().stream()
                .filter(s -> needle.isEmpty() || s.getNom().toLowerCase().contains(needle))
            .filter(s -> batiment == null || batiment.isBlank()
                || (s.getLocalisation() != null && s.getLocalisation().equalsIgnoreCase(batiment)))
                .filter(s -> capaciteMin == null || s.getCapacite() >= capaciteMin)
            .filter(s -> nombreParticipants == null || s.getCapacite() >= nombreParticipants)
            .filter(s -> s.getEquipementListe().stream().map(e -> e.getId()).toList().containsAll(equipementsDemandes))
            .filter(s -> Boolean.TRUE.equals(s.getDisponible()))
                .filter(s -> !disponibiliteService.salleBloqueeParIncident(s.getId()))
                .map(s -> toDto(s, periode
                        ? disponibiliteService.motifOccupation(s.getId(), date, debut, fin).isEmpty()
                        : null))
                .filter(dto -> !seulementLibres || Boolean.TRUE.equals(dto.disponible()))
                .sorted(Comparator.comparing(SalleDto::batiment).thenComparing(SalleDto::nom))
                .toList();
    }

    @Transactional(readOnly = true)
    public SalleDto trouver(Long id) {
        return salleRepository.findById(id)
                .map(s -> toDto(s, null))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Salle introuvable."));
    }

    private SalleDto toDto(Salle s, Boolean disponible) {
        String equipements = s.getEquipementListe().stream().map(e -> e.getNom())
            .sorted().collect(java.util.stream.Collectors.joining(", "));
        return new SalleDto(s.getId(), s.getNom(), s.getLocalisation(), s.getCapacite(),
            null, equipements, disponible);
    }

        @Transactional(readOnly = true)
    public List<OccupationDto> occupations(Long id, LocalDate date) {
        if (!salleRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Salle introuvable.");
        }
        return disponibiliteService.occupations(id, date != null ? date : LocalDate.now());
    }
}