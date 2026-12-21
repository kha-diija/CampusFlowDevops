package com.example.campusflow.config;

import com.example.campusflow.entity.Administrateur;
import com.example.campusflow.entity.AnneeUniversitaire;
import com.example.campusflow.entity.Classe;
import com.example.campusflow.entity.Enseignant;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.entity.Equipement;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.enums.Role;
import com.example.campusflow.repository.AnneeUniversitaireRepository;
import com.example.campusflow.repository.ClasseRepository;
import com.example.campusflow.repository.SalleRepository;
import com.example.campusflow.repository.UtilisateurRepository;
import com.example.campusflow.repository.EquipementRepository;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final AnneeUniversitaireRepository anneeUniversitaireRepository;
    private final ClasseRepository classeRepository;
    private final SalleRepository salleRepository;
    private final EquipementRepository equipementRepository;
    private final com.example.campusflow.repository.ClubAssociationRepository clubRepository;

    @Override
    public void run(String... args) {
        createAdmin();
        createProf();
        createEtudiant();
        createAnneesUniversitaires();
        createClassesDev();
        createSallesDev();
        createProfesseursDev();
        createEquipementsDev();
    }

    private void createAdmin() {
        if (synchroniserCompteExistant("admin@campusflow.ma", "Admin@123", Administrateur.class)) return;
        Administrateur user = new Administrateur();
        user.setNom("Campus");
        user.setPrenom("Administrateur");
        user.setEmail("admin@campusflow.ma");
        user.setMotDePasse(passwordEncoder.encode("Admin@123"));
        user.setRole(Role.ADMIN);
        user.setActif(true);
        utilisateurRepository.save(user);
    }

    private void createProf() {
        if (synchroniserCompteExistant("prof@campusflow.ma", "Prof@123", Enseignant.class)) return;
        Enseignant user = new Enseignant();
        user.setNom("Campus");
        user.setPrenom("Professeur");
        user.setEmail("prof@campusflow.ma");
        user.setMotDePasse(passwordEncoder.encode("Prof@123"));
        user.setRole(Role.PROF);
        user.setActif(true);
        user.setMatricule("PROF-001");
        utilisateurRepository.save(user);
    }

    private void createEtudiant() {
        if (synchroniserCompteExistant("etudiant@campusflow.ma", "Etudiant@123", Etudiant.class)) return;
        Etudiant user = new Etudiant();
        user.setNom("Campus");
        user.setPrenom("Étudiant");
        user.setEmail("etudiant@campusflow.ma");
        user.setMotDePasse(passwordEncoder.encode("Etudiant@123"));
        user.setRole(Role.ETUDIANT);
        user.setActif(true);
        user.setCne("ETU-001");
        // false = responsable de club : il doit présider un club
        user.setResponsableClasse(false);
        Etudiant saved = utilisateurRepository.save(user);
        com.example.campusflow.entity.ClubAssociation club = clubRepository.findByNomIgnoreCase("Club Démo")
            .orElseGet(() -> {
                com.example.campusflow.entity.ClubAssociation nouveau = new com.example.campusflow.entity.ClubAssociation();
                nouveau.setNom("Club Démo");
                return nouveau;
            });
        club.setPresident(saved);
        clubRepository.save(club);
    }

    /**
     * La base dev est persistante : si le compte seed existe déjà, son ancien mot de passe
     * ne doit pas rendre les identifiants de démonstration affichés dans le code inutilisables.
     */
    private boolean synchroniserCompteExistant(String email, String motDePasse, Class<?> typeAttendu) {
        Utilisateur user = utilisateurRepository.findByEmail(email).orElse(null);
        if (user == null) return false;
        if (typeAttendu.isInstance(user)) {
            boolean modifier = false;
            if (!passwordEncoder.matches(motDePasse, user.getMotDePasse())) {
                user.setMotDePasse(passwordEncoder.encode(motDePasse));
                modifier = true;
            }
            if (!Boolean.TRUE.equals(user.getActif())) {
                user.setActif(true);
                modifier = true;
            }
            if (modifier) utilisateurRepository.save(user);
        }
        return true;
    }

    private void createAnneesUniversitaires() {
        if (anneeUniversitaireRepository.count() > 0) return;

        AnneeUniversitaire annee2025 = new AnneeUniversitaire();
        annee2025.setLibelle("2025-2026");
        annee2025.setDateDebut(LocalDate.of(2025, 9, 1));
        annee2025.setDateFin(LocalDate.of(2026, 6, 30));
        anneeUniversitaireRepository.save(annee2025);

        AnneeUniversitaire annee2026 = new AnneeUniversitaire();
        annee2026.setLibelle("2026-2027");
        annee2026.setDateDebut(LocalDate.of(2026, 9, 1));
        annee2026.setDateFin(LocalDate.of(2027, 6, 30));
        anneeUniversitaireRepository.save(annee2026);
    }

    private void createClassesDev() {
        if (classeRepository.findByNomIgnoreCase("GI1").isEmpty()) {
            Classe gi1 = new Classe();
            gi1.setNom("GI1");
            gi1.setNiveau("Première année");
            gi1.setFiliere("Génie informatique");
            classeRepository.save(gi1);
        }
        if (classeRepository.findByNomIgnoreCase("GI2").isEmpty()) {
            Classe gi2 = new Classe();
            gi2.setNom("GI2");
            gi2.setNiveau("Deuxième année");
            gi2.setFiliere("Génie informatique");
            classeRepository.save(gi2);
        }
    }

    private void createSallesDev() {
        for (String[] item : new String[][] {
            {"Salle 101", "40", "Bâtiment A"},
            {"Salle 102", "40", "Bâtiment A"},
            {"Salle 103", "40", "Bâtiment A"},
            {"Labo 1", "25", "Bâtiment informatique"},
            {"Labo 2", "25", "Bâtiment informatique"}
        }) {
            if (salleRepository.findByNomIgnoreCase(item[0]).isPresent()) continue;
            Salle salle = new Salle();
            salle.setNom(item[0]);
            salle.setCapacite(Integer.parseInt(item[1]));
            salle.setLocalisation(item[2]);
            salle.setDisponible(true);
            salleRepository.save(salle);
        }
    }

    private void createProfesseursDev() {
        String[][] professeurs = {
            {"G2B", "prof.g2b@campusflow.ma", "G2B", "Professeur"},
            {"M. Alaoui", "alaoui@campusflow.ma", "ALAOUI", "Alaoui"},
            {"Mme Bennani", "bennani@campusflow.ma", "BENNANI", "Bennani"},
            {"M. Idrissi", "idrissi@campusflow.ma", "IDRISSI", "Idrissi"},
            {"M. Tazi", "tazi@campusflow.ma", "TAZI", "Tazi"},
            {"Mme Chraibi", "chraibi@campusflow.ma", "CHRAIBI", "Chraibi"},
            {"Mme Fassi", "fassi@campusflow.ma", "FASSI", "Fassi"}
        };

        for (String[] item : professeurs) {
            if (utilisateurRepository.findByEmail(item[1]).isPresent()) continue;
            Enseignant enseignant = new Enseignant();
            enseignant.setNom(item[3]);
            enseignant.setPrenom("Campus");
            enseignant.setEmail(item[1]);
            enseignant.setMotDePasse(passwordEncoder.encode("Prof@123"));
            enseignant.setRole(Role.PROF);
            enseignant.setActif(true);
            enseignant.setMatricule(item[0]);
            utilisateurRepository.save(enseignant);
        }
    }

    private void createEquipementsDev() {
        String[][] equipements = {
            {"Tableau blanc", "Tableau blanc pour l'affichage des cours"},
            {"Vidéoprojecteur", "Vidéoprojecteur pour présentations et projections"},
            {"Microphone", "Microphone pour les salles et amphithéâtres"},
            {"Ordinateur", "Ordinateur disponible dans la salle"},
            {"Haut-parleurs", "Système audio pour diffusion pédagogique"},
            {"Visioconférence", "Matériel de visioconférence"}
        };

        for (String[] item : equipements) {
            boolean exists = equipementRepository.findAll().stream()
                .anyMatch(equipement -> equipement.getNom().equalsIgnoreCase(item[0]));
            if (exists) continue;

            Equipement equipement = new Equipement();
            equipement.setNom(item[0]);
            equipement.setDescription(item[1]);
            equipementRepository.save(equipement);
        }
    }
}
