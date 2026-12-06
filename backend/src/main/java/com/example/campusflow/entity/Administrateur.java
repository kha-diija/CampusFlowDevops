package com.example.campusflow.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "administrateur")
@Getter
@Setter
@NoArgsConstructor
public class Administrateur extends Utilisateur {
    @OneToMany(mappedBy = "administrateur", fetch = jakarta.persistence.FetchType.LAZY)
    @lombok.ToString.Exclude
    private java.util.List<Annonce> annonces = new java.util.ArrayList<>();
}
