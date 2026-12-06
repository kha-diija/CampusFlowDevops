package com.example.campusflow.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "annee_universitaire")
@Getter
@Setter
@NoArgsConstructor
public class AnneeUniversitaire {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String libelle;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDate dateFin;

    @OneToMany(mappedBy = "anneeUniversitaire", fetch = FetchType.LAZY)
    private List<AffectationAnnuelle> affectationsAnnuelles = new ArrayList<>();

    @OneToMany(mappedBy = "anneeUniversitaire", fetch = FetchType.LAZY)
    private List<ReservationRecurrente> reservationsRecurrentes = new ArrayList<>();

    @OneToMany(mappedBy = "anneeUniversitaire", fetch = FetchType.LAZY)
    private List<EmploiDuTemps> emploisDuTemps = new ArrayList<>();
}
