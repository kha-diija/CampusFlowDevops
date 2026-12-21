package com.example.campusflow.service;

import com.example.campusflow.dto.CoursCsvPreview;
import com.example.campusflow.dto.CoursProgrammeResponse;
import com.example.campusflow.dto.CsvValidationError;
import com.example.campusflow.dto.CsvValidationReport;
import com.example.campusflow.dto.EmploiDuTempsResponse;
import com.example.campusflow.dto.ImportEmploiDuTempsRequest;
import com.example.campusflow.entity.AnneeUniversitaire;
import com.example.campusflow.entity.Classe;
import com.example.campusflow.entity.CoursProgramme;
import com.example.campusflow.entity.EmploiDuTemps;
import com.example.campusflow.entity.Enseignant;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.repository.AnneeUniversitaireRepository;
import com.example.campusflow.repository.ClasseRepository;
import com.example.campusflow.repository.CoursProgrammeRepository;
import com.example.campusflow.repository.EmploiDuTempsRepository;
import com.example.campusflow.repository.EnseignantRepository;
import com.example.campusflow.repository.SalleRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.io.BufferedReader;
import java.io.StringReader;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class EmploiDuTempsService {

    private static final Set<String> JOURS = Set.of("LUNDI", "MARDI", "MERCREDI", "JEUDI", "VENDREDI", "SAMEDI", "DIMANCHE");

    private final EmploiDuTempsRepository emploiDuTempsRepository;
    private final CoursProgrammeRepository coursProgrammeRepository;
    private final AnneeUniversitaireRepository anneeUniversitaireRepository;
    private final ClasseRepository classeRepository;
    private final EnseignantRepository enseignantRepository;
    private final SalleRepository salleRepository;
    private final DisponibiliteService disponibiliteService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<EmploiDuTempsResponse> findAll() {
        return emploiDuTempsRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<CoursProgrammeResponse> findCours(Long emploiDuTempsId,
                                                   String jour,
                                                   Long classeId,
                                                   Long enseignantId,
                                                   Long salleId,
                                                   String matiere) {
        if (!emploiDuTempsRepository.existsById(emploiDuTempsId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Emploi du temps introuvable.");
        }

        return coursProgrammeRepository.findByEmploiDuTempsId(emploiDuTempsId).stream()
            .filter(c -> jour == null || c.getJour().equalsIgnoreCase(jour))
            .filter(c -> classeId == null || c.getClasse().getId().equals(classeId))
            .filter(c -> enseignantId == null || c.getEnseignant().getId().equals(enseignantId))
            .filter(c -> salleId == null || c.getSalle().getId().equals(salleId))
            .filter(c -> matiere == null || c.getMatiere().toLowerCase(Locale.ROOT).contains(matiere.toLowerCase(Locale.ROOT)))
            .map(this::toCoursResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<CoursProgrammeResponse> mesCours(Utilisateur utilisateur, Long anneeUniversitaireId) {
        if (utilisateur == null) {
            return List.of();
        }
        List<EmploiDuTemps> emplois = emploiDuTempsRepository.findAll();
        if (anneeUniversitaireId != null) {
            Long anneeId = anneeUniversitaireId;
            emplois = emplois.stream()
                .filter(emploi -> emploi.getAnneeUniversitaire() != null
                    && anneeId.equals(emploi.getAnneeUniversitaire().getId()))
                .toList();
        }
        java.util.Map<Long, EmploiDuTemps> derniersParAnnee = new java.util.LinkedHashMap<>();
        for (EmploiDuTemps emploi : emplois) {
            if (emploi.getAnneeUniversitaire() == null) {
                continue;
            }
            Long anneeId = emploi.getAnneeUniversitaire().getId();
            EmploiDuTemps existing = derniersParAnnee.get(anneeId);
            if (existing == null || emploi.getVersion() > existing.getVersion()) {
                derniersParAnnee.put(anneeId, emploi);
            }
        }
        LocalDate today = LocalDate.now();
        java.util.Collection<EmploiDuTemps> selection = derniersParAnnee.values().stream()
            .filter(emploi -> emploi.getAnneeUniversitaire().getDateDebut() == null
                || emploi.getAnneeUniversitaire().getDateFin() == null
                || (!today.isBefore(emploi.getAnneeUniversitaire().getDateDebut())
                    && !today.isAfter(emploi.getAnneeUniversitaire().getDateFin())))
            .toList();
        if (selection.isEmpty()) {
            selection = derniersParAnnee.values();
        }
        List<CoursProgrammeResponse> result = new ArrayList<>();
        for (EmploiDuTemps emploi : selection) {
            for (CoursProgramme cours : coursProgrammeRepository.findByEmploiDuTempsId(emploi.getId())) {
                boolean autorise = switch (utilisateur.getRole()) {
                    case PROF -> cours.getEnseignant() != null
                        && utilisateur.getId().equals(cours.getEnseignant().getId());
                    case ETUDIANT -> utilisateur instanceof Etudiant etudiant
                        && cours.getClasse() != null
                        && etudiant.getClasses().stream().anyMatch(classe -> classe.getId().equals(cours.getClasse().getId()));
                    default -> false;
                };
                if (autorise) {
                    result.add(toCoursResponse(cours));
                }
            }
        }
        return result;
    }

    @Transactional(readOnly = true)
    public CsvValidationReport validateCsv(ImportEmploiDuTempsRequest request) {
        AnneeUniversitaire annee = getAnnee(request.anneeUniversitaireId());
        List<CsvValidationError> errors = new ArrayList<>();
        List<CoursCsvPreview> preview = new ArrayList<>();
        List<ValidatedRow> rows = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new StringReader(request.csvContent()))) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                errors.add(new CsvValidationError(1, "CSV", "", "Le fichier est vide."));
                return report(0, errors, preview);
            }

            Map<String, Integer> headers = parseHeaders(headerLine);
            List<String> required = List.of("classe", "professeur", "matiere", "salle", "jour", "heureDebut", "heureFin");
            for (String column : required) {
                if (!headers.containsKey(normalizeHeader(column))) {
                    errors.add(new CsvValidationError(1, column, "", "Colonne obligatoire manquante."));
                }
            }
            if (errors.size() > 0) {
                return report(0, errors, preview);
            }

            int line = 1;
            String lineValue;
            while ((lineValue = reader.readLine()) != null) {
                line++;
                if (lineValue.isBlank()) {
                    errors.add(new CsvValidationError(line, "ligne", "", "Ligne vide."));
                    continue;
                }

                String[] values = splitCsv(lineValue);
                if (values.length != required.size()) {
                    errors.add(new CsvValidationError(line, "CSV", lineValue,
                        "Nombre de colonnes incorrect."));
                    continue;
                }

                String classeNom = value(values, headers, "classe").trim();
                String enseignantValue = value(values, headers, "professeur").trim();
                String matiere = value(values, headers, "matiere").trim();
                String salleNom = value(values, headers, "salle").trim();
                String jour = value(values, headers, "jour").trim().toUpperCase(Locale.ROOT);
                String debutText = value(values, headers, "heureDebut").trim();
                String finText = value(values, headers, "heureFin").trim();

                preview.add(new CoursCsvPreview(line, classeNom, enseignantValue, matiere, salleNom, jour, debutText, finText));

                boolean valid = true;
                Classe classe = classeRepository.findByNomIgnoreCase(classeNom).orElse(null);
                if (classe == null) {
                    errors.add(new CsvValidationError(line, "classe", classeNom, "Classe inexistante."));
                    valid = false;
                }

                Enseignant enseignant = enseignantRepository.findByMatriculeIgnoreCase(enseignantValue).orElse(null);
                if (enseignant == null) {
                    enseignant = null;
                    errors.add(new CsvValidationError(line, "professeur", enseignantValue, "Enseignant introuvable."));
                    valid = false;
                }

                Salle salle = salleRepository.findByNomIgnoreCase(salleNom).orElse(null);
                if (salle == null) {
                    errors.add(new CsvValidationError(line, "salle", salleNom, "Salle inexistante."));
                    valid = false;
                }

                if (!JOURS.contains(jour)) {
                    errors.add(new CsvValidationError(line, "jour", jour, "Jour invalide."));
                    valid = false;
                }

                LocalTime debut;
                LocalTime fin;
                try {
                    debut = parseHeure(debutText);
                } catch (DateTimeParseException exception) {
                    debut = null;
                    errors.add(new CsvValidationError(line, "heureDebut", debutText, "Heure invalide (format attendu HH:mm)."));
                    valid = false;
                }

                try {
                    fin = parseHeure(finText);
                } catch (DateTimeParseException exception) {
                    fin = null;
                    errors.add(new CsvValidationError(line, "heureFin", finText, "Heure invalide (format attendu HH:mm)."));
                    valid = false;
                }

                if (debut != null && fin != null && !debut.isBefore(fin)) {
                    errors.add(new CsvValidationError(line, "heureFin", finText, "L'heure de début doit précéder l'heure de fin."));
                    valid = false;
                }

                if (matiere.isBlank()) {
                    errors.add(new CsvValidationError(line, "matiere", matiere, "Matière obligatoire."));
                    valid = false;
                }

                if (valid) {
                    rows.add(new ValidatedRow(line, jour, debut, fin, matiere, salle, enseignant, classe));
                }
            }

            detectConflicts(rows, errors);
            detectConflictsAvecReservations(rows, annee, errors);
            int validLines = rows.size();
            return reportWithConflicts(line - 1, validLines, validLines, errors, preview);
        } catch (Exception exception) {
            errors.add(new CsvValidationError(1, "CSV", "", "Impossible de lire le fichier CSV."));
            return report(0, errors, preview);
        }
    }

    @Transactional
    public EmploiDuTempsResponse confirm(ImportEmploiDuTempsRequest request) {
        // Verrouille les salles concernées : aucune réservation ne peut être acceptée/créée sur
        // ces salles entre la dernière vérification et l'enregistrement de la nouvelle version.
        verrouillerSallesDuCsv(request.csvContent());
        CsvValidationReport report = validateCsv(request);
        if (!report.errors().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Importation refusée : le rapport contient des erreurs bloquantes ("
                    + report.errors().size() + "). Aucune donnée n'a été modifiée.");
        }

        AnneeUniversitaire annee = getAnnee(request.anneeUniversitaireId());
        int nextVersion = emploiDuTempsRepository
            .findTopByAnneeUniversitaireIdOrderByVersionDesc(annee.getId())
            .map(existing -> existing.getVersion() + 1)
            .orElse(1);

        EmploiDuTemps emploi = new EmploiDuTemps();
        emploi.setAnneeUniversitaire(annee);
        emploi.setDateImportation(LocalDateTime.now());
        emploi.setVersion(nextVersion);

        ParsedCsv parsed = parseConfirmed(request.csvContent(), annee);
        for (CoursData data : parsed.courses()) {
            CoursProgramme cours = new CoursProgramme();
            cours.setEmploiDuTemps(emploi);
            cours.setJour(data.jour());
            cours.setHeureDebut(data.debut());
            cours.setHeureFin(data.fin());
            cours.setMatiere(data.matiere());
            cours.setSalle(data.salle());
            cours.setEnseignant(data.enseignant());
            cours.setClasse(data.classe());
            emploi.getCoursProgrammes().add(cours);
        }

        EmploiDuTemps saved = emploiDuTempsRepository.save(emploi);
        auditService.enregistrerAction("EMPLOI_DU_TEMPS_IMPORTE:" + saved.getId(), null,
            "ANNEE=" + annee.getLibelle() + ";VERSION=" + saved.getVersion()
                + ";COURS=" + saved.getCoursProgrammes().size());
        return toResponse(saved);
    }

    private ParsedCsv parseConfirmed(String csvContent, AnneeUniversitaire annee) {
        List<CoursData> courses = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new StringReader(csvContent))) {
            Map<String, Integer> headers = parseHeaders(reader.readLine());
            String lineValue;
            while ((lineValue = reader.readLine()) != null) {
                if (lineValue.isBlank()) continue;
                String[] values = splitCsv(lineValue);
                String classeNom = value(values, headers, "classe").trim();
                String enseignantMatricule = value(values, headers, "professeur").trim();
                String salleNom = value(values, headers, "salle").trim();
                Classe classe = classeRepository.findByNomIgnoreCase(classeNom).orElseThrow();
                Enseignant enseignant = enseignantRepository.findByMatriculeIgnoreCase(enseignantMatricule).orElseThrow();
                Salle salle = salleRepository.findByNomIgnoreCase(salleNom).orElseThrow();
                courses.add(new CoursData(
                    value(values, headers, "jour").trim().toUpperCase(Locale.ROOT),
                    parseHeure(value(values, headers, "heureDebut")),
                    parseHeure(value(values, headers, "heureFin")),
                    value(values, headers, "matiere").trim(), salle, enseignant, classe));
            }
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de confirmer le fichier CSV.");
        }
        return new ParsedCsv(courses);
    }

    /**
     * Pour chaque cours valide du CSV, vérifie que le créneau hebdomadaire ne chevauche aucune
     * réservation (en attente ou acceptée) ni affectation annuelle de club à partir d'aujourd'hui
     * jusqu'à la fin de l'année universitaire. Un seul conflit rend l'import impossible.
     */
    private void detectConflictsAvecReservations(List<ValidatedRow> rows, AnneeUniversitaire annee,
                                                  List<CsvValidationError> errors) {
        LocalDate aujourdHui = LocalDate.now();
        LocalDate depuis = annee.getDateDebut() != null && annee.getDateDebut().isAfter(aujourdHui)
            ? annee.getDateDebut() : aujourdHui;
        LocalDate jusqua = annee.getDateFin() != null ? annee.getDateFin() : depuis.plusYears(1);
        if (jusqua.isBefore(depuis)) {
            return; // année terminée : aucune réservation future possible
        }
        for (ValidatedRow row : rows) {
            List<String> conflits = disponibiliteService.conflitsCreneauHebdomadaire(
                row.salle().getId(), row.jour(), row.debut(), row.fin(), depuis, jusqua);
            if (!conflits.isEmpty()) {
                String detail = String.join(" ; ", conflits.stream().limit(3).toList())
                    + (conflits.size() > 3 ? " (+" + (conflits.size() - 3) + " autre(s))" : "");
                errors.add(new CsvValidationError(row.line(), "salle", row.salle().getNom(),
                    "Conflit avec une réservation existante : " + detail + "."));
            }
        }
    }

    private void verrouillerSallesDuCsv(String csvContent) {
        List<Long> ids = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new StringReader(csvContent))) {
            Map<String, Integer> headers = parseHeaders(reader.readLine());
            String ligne;
            while ((ligne = reader.readLine()) != null) {
                if (ligne.isBlank()) continue;
                String nom = value(splitCsv(ligne), headers, "salle").trim();
                salleRepository.findByNomIgnoreCase(nom).ifPresent(salle -> {
                    if (!ids.contains(salle.getId())) ids.add(salle.getId());
                });
            }
        } catch (Exception exception) {
            return; // le rapport de validation expliquera le problème de lecture
        }
        ids.stream().sorted().forEach(salleRepository::findByIdForUpdate); // ordre fixe : pas de deadlock
    }

    private void detectConflicts(List<ValidatedRow> rows, List<CsvValidationError> errors) {
        for (int i = 0; i < rows.size(); i++) {
            ValidatedRow current = rows.get(i);
            for (int j = i + 1; j < rows.size(); j++) {
                ValidatedRow other = rows.get(j);
                if (!current.jour().equals(other.jour()) || !current.debut().isBefore(other.fin()) || !other.debut().isBefore(current.fin())) continue;

                if (current.salle().getId().equals(other.salle().getId())) {
                    errors.add(new CsvValidationError(current.line(), "salle", current.salle().getNom(),
                        "Conflit d'occupation de salle avec la ligne " + other.line() + "."));
                }
                if (current.enseignant().getId().equals(other.enseignant().getId())) {
                    errors.add(new CsvValidationError(current.line(), "professeur", current.enseignant().getMatricule(),
                        "Conflit de même enseignant avec la ligne " + other.line() + "."));
                }
                if (current.classe().getId().equals(other.classe().getId())) {
                    errors.add(new CsvValidationError(current.line(), "classe", current.classe().getNom(),
                        "Conflit de même classe avec la ligne " + other.line() + "."));
                }
            }
        }
    }

    private Map<String, Integer> parseHeaders(String headerLine) {
        Map<String, Integer> headers = new LinkedHashMap<>();
        if (headerLine == null) return headers;
        String[] values = splitCsv(headerLine);
        for (int i = 0; i < values.length; i++) {
            headers.put(normalizeHeader(values[i]), i);
        }
        return headers;
    }

    private String value(String[] values, Map<String, Integer> headers, String column) {
        Integer index = headers.get(normalizeHeader(column));
        return index == null || index >= values.length ? "" : values[index];
    }

    /** Accepte la virgule ET le point-virgule (Excel en français enregistre les CSV avec « ; »). */
    private String[] splitCsv(String line) {
        char separateur = detecterSeparateur(line);
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') quotes = !quotes;
            else if (c == separateur && !quotes) {
                values.add(current.toString());
                current.setLength(0);
            } else current.append(c);
        }
        values.add(current.toString());
        return values.toArray(String[]::new);
    }

    private char detecterSeparateur(String line) {
        int virgules = 0;
        int pointsVirgules = 0;
        boolean quotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') quotes = !quotes;
            else if (!quotes && c == ',') virgules++;
            else if (!quotes && c == ';') pointsVirgules++;
        }
        return pointsVirgules > virgules ? ';' : ',';
    }

    /** « 8:00 » devient « 08:00 » ; « 08:00:00 » reste valide. */
    private LocalTime parseHeure(String texte) {
        String t = texte == null ? "" : texte.trim().replace('h', ':').replace('H', ':');
        if (t.matches("\\d:\\d{2}(:\\d{2})?")) t = "0" + t;
        if (t.matches("\\d{2}:")) t = t + "00";
        return LocalTime.parse(t);
    }

    private CsvValidationReport report(int totalLines, List<CsvValidationError> errors, List<CoursCsvPreview> preview) {
        int invalid = errors.isEmpty() ? 0 : (int) errors.stream().map(CsvValidationError::line).distinct().count();
        int valid = Math.max(0, preview.size() - invalid);
        return new CsvValidationReport(totalLines, valid, invalid,
            (int) errors.stream().filter(e -> e.message().startsWith("Conflit")).count(), errors, preview);
    }

    private CsvValidationReport reportWithConflicts(int totalLines, int validLines, int unusedValid,
                                                    List<CsvValidationError> errors,
                                                    List<CoursCsvPreview> preview) {
        int conflictCount = (int) errors.stream().filter(error -> error.message().toLowerCase(Locale.ROOT).contains("conflit")).count();
        int invalidLines = errors.stream().map(CsvValidationError::line).collect(java.util.stream.Collectors.toSet()).size();
        return new CsvValidationReport(totalLines, validLines, invalidLines, conflictCount, errors, preview);
    }

    private AnneeUniversitaire getAnnee(Long id) {
        return anneeUniversitaireRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Année universitaire introuvable."));
    }

    private EmploiDuTempsResponse toResponse(EmploiDuTemps emploi) {
        return new EmploiDuTempsResponse(
            emploi.getId(), emploi.getAnneeUniversitaire().getId(), emploi.getAnneeUniversitaire().getLibelle(),
            emploi.getVersion(), emploi.getDateImportation(), emploi.getCoursProgrammes().size());
    }

    private CoursProgrammeResponse toCoursResponse(CoursProgramme cours) {
        return new CoursProgrammeResponse(
            cours.getId(), cours.getJour(), cours.getHeureDebut(), cours.getHeureFin(), cours.getMatiere(),
            cours.getSalle().getNom(), cours.getEnseignant().getMatricule(), cours.getClasse().getNom());
    }

    private record ValidatedRow(int line, String jour, LocalTime debut, LocalTime fin, String matiere,
                                Salle salle, Enseignant enseignant, Classe classe) {}

    private record CoursData(String jour, LocalTime debut, LocalTime fin, String matiere,
                             Salle salle, Enseignant enseignant, Classe classe) {}

    private record ParsedCsv(List<CoursData> courses) {}

    private String normalizeHeader(String header) {
        if (header == null) return "";
        String normalized = header
            .replace("\uFEFF", "")
            .trim()
            .toLowerCase(Locale.ROOT)
            .replace("é", "e")
            .replace("è", "e")
            .replace("ê", "e")
            .replace("à", "a")
            .replace("_", "")
            .replace("-", "")
            .replace(" ", "");

        return switch (normalized) {
            case "heuredebut", "heuredeb", "debut" -> "heuredebut";
            case "heurefin", "heuref", "fin" -> "heurefin";
            default -> normalized;
        };
    }
}
