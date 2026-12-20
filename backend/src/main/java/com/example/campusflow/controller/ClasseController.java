package com.example.campusflow.controller;

import com.example.campusflow.dto.ClasseOptionDto;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.enums.Role;
import com.example.campusflow.repository.ClasseRepository;
import com.example.campusflow.repository.UtilisateurRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/classes")
@RequiredArgsConstructor
public class ClasseController {
    private final ClasseRepository classeRepository;
    private final UtilisateurRepository utilisateurRepository;

    @GetMapping
    public List<ClasseOptionDto> lister(Authentication authentication) {
        Utilisateur user = utilisateurRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
        List<com.example.campusflow.entity.Classe> classes = user.getRole() == Role.ETUDIANT && user instanceof Etudiant student
                ? student.getClasses() : classeRepository.findAll();
        return classes.stream().map(classe -> new ClasseOptionDto(classe.getId(), classe.getNom(),
                classe.getFiliere(), classe.getNiveau())).toList();
    }
}
