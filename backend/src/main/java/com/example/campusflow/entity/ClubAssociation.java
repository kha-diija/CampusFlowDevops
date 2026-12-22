package com.example.campusflow.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "club_association")
@Getter
@Setter
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
public class ClubAssociation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @ToString.Include
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column(length = 2000)
    private String description;

    @Column(length = 255)
    private String email;

    @Column(name = "actif", nullable = false)
    private Boolean actif = true;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "president_id", unique = true)
    private Etudiant president;

    @OneToMany(mappedBy = "club", fetch = FetchType.LAZY)
    @ToString.Exclude
    private List<Reservation> reservations = new ArrayList<>();

    @OneToMany(mappedBy = "club", fetch = FetchType.LAZY)
    @ToString.Exclude
    private List<AffectationAnnuelle> affectationsAnnuelles = new ArrayList<>();

    @OneToMany(mappedBy = "club", fetch = FetchType.LAZY)
    @ToString.Exclude
    private List<HistoriquePresidentClub> historiquePresidents = new ArrayList<>();
}
