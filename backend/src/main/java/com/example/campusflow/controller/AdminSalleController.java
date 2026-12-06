package com.example.campusflow.controller;

import com.example.campusflow.dto.EquipementResponse;
import com.example.campusflow.dto.SalleRequest;
import com.example.campusflow.dto.SalleResponse;
import com.example.campusflow.entity.Equipement;
import com.example.campusflow.repository.EquipementRepository;
import com.example.campusflow.service.AdminSalleService;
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
@RequestMapping("/admin/salles")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminSalleController {

    private final AdminSalleService adminSalleService;
    private final EquipementRepository equipementRepository;

    @GetMapping
    public List<SalleResponse> findAll() {
        return adminSalleService.findAll();
    }

    @GetMapping("/{id}")
    public SalleResponse findById(@PathVariable Long id) {
        return adminSalleService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SalleResponse create(@Valid @RequestBody SalleRequest request) {
        return adminSalleService.create(request);
    }

    @PutMapping("/{id}")
    public SalleResponse update(@PathVariable Long id, @Valid @RequestBody SalleRequest request) {
        return adminSalleService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        adminSalleService.delete(id);
    }

    @GetMapping("/equipements/all")
    public List<EquipementResponse> findAllEquipments() {
        return equipementRepository.findAll().stream()
            .map(equipment -> new EquipementResponse(equipment.getId(), equipment.getNom(), equipment.getDescription()))
            .toList();
    }
}
