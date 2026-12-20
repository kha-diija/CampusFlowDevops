package com.example.campusflow.controller;

import com.example.campusflow.dto.AnneeUniversitaireResponse;
import com.example.campusflow.repository.AnneeUniversitaireRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/annees-universitaires")
@RequiredArgsConstructor
public class AnneeUniversitaireController {
    private final AnneeUniversitaireRepository repository;

    @GetMapping
    public java.util.List<AnneeUniversitaireResponse> lister() {
        return repository.findAll().stream().map(a -> new AnneeUniversitaireResponse(
                a.getId(), a.getLibelle(), a.getDateDebut(), a.getDateFin())).toList();
    }
}