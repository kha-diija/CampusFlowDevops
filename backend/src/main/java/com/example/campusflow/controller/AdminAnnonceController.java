package com.example.campusflow.controller;

import com.example.campusflow.dto.AnnonceDto;
import com.example.campusflow.dto.AnnonceRequest;
import com.example.campusflow.service.AnnonceService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/annonces")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminAnnonceController {

    private final AnnonceService annonceService;

    @GetMapping
    public List<AnnonceDto> lister() {
        return annonceService.listerPourAdministration();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AnnonceDto creer(@Valid @RequestBody AnnonceRequest request) {
        return annonceService.creer(request);
    }

    @PutMapping("/{id}")
    public AnnonceDto modifier(@PathVariable Long id, @Valid @RequestBody AnnonceRequest request) {
        return annonceService.modifier(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        annonceService.supprimer(id);
    }
}
