package com.example.campusflow.controller;

import com.example.campusflow.dto.AnneeUniversitaireResponse;
import com.example.campusflow.dto.CoursProgrammeResponse;
import com.example.campusflow.dto.CsvValidationReport;
import com.example.campusflow.dto.EmploiDuTempsResponse;
import com.example.campusflow.dto.ImportEmploiDuTempsRequest;
import com.example.campusflow.repository.AnneeUniversitaireRepository;
import com.example.campusflow.service.EmploiDuTempsService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/admin/emplois-du-temps")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class EmploiDuTempsController {

    private final EmploiDuTempsService emploiDuTempsService;
    private final AnneeUniversitaireRepository anneeUniversitaireRepository;

    @GetMapping
    public List<EmploiDuTempsResponse> findAll() {
        return emploiDuTempsService.findAll();
    }

    @GetMapping("/annees")
    public List<AnneeUniversitaireResponse> findAnnees() {
        return anneeUniversitaireRepository.findAll().stream()
            .map(annee -> new AnneeUniversitaireResponse(
                annee.getId(), annee.getLibelle(), annee.getDateDebut(), annee.getDateFin()))
            .toList();
    }

    @GetMapping("/{id}/cours")
    public List<CoursProgrammeResponse> findCours(
        @PathVariable Long id,
        @RequestParam(required = false) String jour,
        @RequestParam(required = false) Long classeId,
        @RequestParam(required = false) Long enseignantId,
        @RequestParam(required = false) Long salleId,
        @RequestParam(required = false) String matiere
    ) {
        return emploiDuTempsService.findCours(id, jour, classeId, enseignantId, salleId, matiere);
    }

    @PostMapping("/validate")
    public CsvValidationReport validate(@RequestParam("anneeUniversitaireId") Long anneeUniversitaireId,
                                        @RequestParam("file") MultipartFile file) {
        validateCsvFile(file);
        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            return emploiDuTempsService.validateCsv(
                new ImportEmploiDuTempsRequest(anneeUniversitaireId, content));
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de lire le fichier CSV.");
        }
    }

    @PostMapping("/confirm")
    public EmploiDuTempsResponse confirm(@Valid @RequestBody ImportEmploiDuTempsRequest request) {
        return emploiDuTempsService.confirm(request);
    }

    private void validateCsvFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le fichier CSV est vide.");
        }
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase().endsWith(".csv")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le fichier doit être au format CSV.");
        }
    }
}
