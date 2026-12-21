package com.example.campusflow.controller;

import com.example.campusflow.dto.AdminUserResponse;
import com.example.campusflow.dto.CreateUserRequest;
import com.example.campusflow.dto.ResetPasswordRequest;
import com.example.campusflow.dto.UpdateUserRequest;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.repository.UtilisateurRepository;
import com.example.campusflow.service.AdminUserService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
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
@RequestMapping("/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AdminUserService adminUserService;
    private final UtilisateurRepository utilisateurRepository;

    @GetMapping
    public List<AdminUserResponse> findAll() {
        return adminUserService.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminUserResponse create(@Valid @RequestBody CreateUserRequest request) {
        return adminUserService.create(request);
    }

    @PutMapping("/{id}")
    public AdminUserResponse update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request,
                                    Authentication authentication) {
        return adminUserService.update(id, request, acteur(authentication));
    }

    @PatchMapping("/{id}/status")
    public AdminUserResponse setStatus(@PathVariable Long id, @RequestBody Map<String, Boolean> body,
                                       Authentication authentication) {
        Boolean actif = body.get("actif");
        if (actif == null) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Le champ actif est obligatoire.");
        }
        return adminUserService.setStatus(id, actif, acteur(authentication));
    }

    @PostMapping("/{id}/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request,
                              Authentication authentication) {
        adminUserService.resetPassword(id, request, acteur(authentication));
    }

    private Utilisateur acteur(Authentication authentication) {
        return utilisateurRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
    }
}
