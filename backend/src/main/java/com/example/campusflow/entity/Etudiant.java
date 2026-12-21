package com.example.campusflow.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "etudiant")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class Etudiant extends Utilisateur {

    @Column(name = "responsable_classe", nullable = false)
    private Boolean responsableClasse = false;

    public Boolean getIsClassRepresentative() {
        return responsableClasse;
    }

    public void setIsClassRepresentative(Boolean isClassRepresentative) {
        this.responsableClasse = isClassRepresentative;
    }

    public Boolean getIsClubPresident() {
        return clubPreside != null;
    }

    @Column(name = "cne", unique = true, nullable = false)
    private String cne;

    @jakarta.persistence.ManyToMany(fetch = jakarta.persistence.FetchType.LAZY)
    @jakarta.persistence.JoinTable(
        name = "etudiant_classe",
        joinColumns = @jakarta.persistence.JoinColumn(name = "etudiant_id"),
        inverseJoinColumns = @jakarta.persistence.JoinColumn(name = "classe_id")
    )
    @lombok.ToString.Exclude
    private java.util.List<Classe> classes = new java.util.ArrayList<>();

    @jakarta.persistence.OneToOne(mappedBy = "president", fetch = jakarta.persistence.FetchType.LAZY)
    @lombok.ToString.Exclude
    private ClubAssociation clubPreside;
}
