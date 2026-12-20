package com.example.campusflow.service;

import com.example.campusflow.dto.AnnonceDto;
import com.example.campusflow.dto.DashboardPersonnelDto;
import com.example.campusflow.entity.CoursProgramme;
import com.example.campusflow.entity.Salle;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.repository.CoursProgrammeRepository;
import com.example.campusflow.repository.SalleRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DashboardPersonnelService {
    private final SalleRepository salleRepository;
    private final CoursProgrammeRepository coursProgrammeRepository;
    private final DisponibiliteService disponibiliteService;
    private final AnnonceService annonceService;

    @Transactional(readOnly = true)
    public DashboardPersonnelDto get() {
        return get(null);
    }

    @Transactional(readOnly = true)
    public DashboardPersonnelDto get(Utilisateur utilisateur) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        LocalTime beginning = now.toLocalTime().withSecond(0).withNano(0);
        LocalTime ending = beginning.plusMinutes(1);
        List<Salle> rooms = salleRepository.findAll();
        long occupied = rooms.stream().filter(room -> disponibiliteService
                .motifOccupation(room.getId(), today, beginning, ending).isPresent()).count();
        List<AnnonceDto> announcements = annonceService.listerPubliees(utilisateur, null);
        long recent = announcements.stream().filter(item -> item.datePublication() != null
                && item.datePublication().isAfter(now.minusDays(7))).count();
        long scheduledToday = coursProgrammeRepository.findAll().stream().filter(course -> scheduledOn(course, today)).count();
        return new DashboardPersonnelDto(rooms.size(), rooms.size() - occupied, occupied, scheduledToday,
                recent, announcements.stream().limit(3).toList());
    }

    private boolean scheduledOn(CoursProgramme course, LocalDate date) {
        DayOfWeek weekday = date.getDayOfWeek();
        String french = switch (weekday) {
            case MONDAY -> "LUNDI"; case TUESDAY -> "MARDI"; case WEDNESDAY -> "MERCREDI";
            case THURSDAY -> "JEUDI"; case FRIDAY -> "VENDREDI"; case SATURDAY -> "SAMEDI"; case SUNDAY -> "DIMANCHE";
        };
        LocalDate start = course.getEmploiDuTemps().getAnneeUniversitaire().getDateDebut();
        LocalDate end = course.getEmploiDuTemps().getAnneeUniversitaire().getDateFin();
        return french.equalsIgnoreCase(course.getJour()) && (start == null || !date.isBefore(start))
                && (end == null || !date.isAfter(end));
    }
}
