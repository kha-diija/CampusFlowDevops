package com.example.campusflow.controller;

import com.example.campusflow.repository.ClubAssociationRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/clubs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminClubController {
    private final ClubAssociationRepository repository;

    @GetMapping
    public List<ClubResponse> lister() {
        return repository.findAll().stream().map(club -> new ClubResponse(club.getId(), club.getNom())).toList();
    }

    public record ClubResponse(Long id, String nom) { }
}
