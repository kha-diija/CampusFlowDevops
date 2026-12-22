package com.example.campusflow.controller;

import com.example.campusflow.dto.AdminClubRequest;
import com.example.campusflow.dto.AdminClubResponse;
import com.example.campusflow.service.AdminClubService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/clubs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminClubController {
    private final AdminClubService service;

    @GetMapping
    public List<AdminClubResponse> lister() {
        return service.findAll();
    }

    @GetMapping("/actifs")
    public List<AdminClubResponse> actifs() { return service.findActive(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminClubResponse creer(@Valid @RequestBody AdminClubRequest request) { return service.create(request); }

    @PutMapping("/{id}")
    public AdminClubResponse modifier(@PathVariable Long id, @Valid @RequestBody AdminClubRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public AdminClubResponse statut(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        Boolean actif = body.get("actif");
        if (actif == null) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,
            "Le champ actif est obligatoire.");
        return service.setStatus(id, actif);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) { service.delete(id); }
}
