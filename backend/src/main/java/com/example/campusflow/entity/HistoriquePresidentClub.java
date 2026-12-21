package com.example.campusflow.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "historique_president_club")
@Getter
@Setter
@NoArgsConstructor
public class HistoriquePresidentClub {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "club_id", nullable = false)
    private ClubAssociation club;

    @Column(name = "ancien_president_id")
    private Long ancienPresidentId;

    @Column(name = "ancien_president_nom")
    private String ancienPresidentNom;

    @Column(name = "nouveau_president_id")
    private Long nouveauPresidentId;

    @Column(name = "nouveau_president_nom")
    private String nouveauPresidentNom;

    @Column(name = "date_changement", nullable = false)
    private LocalDateTime dateChangement;

    @PrePersist
    void onCreate() {
        if (dateChangement == null) dateChangement = LocalDateTime.now();
    }
}