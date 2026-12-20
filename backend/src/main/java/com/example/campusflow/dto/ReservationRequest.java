package com.example.campusflow.dto;

import com.example.campusflow.enums.TypeActivite;
import com.example.campusflow.enums.TypeReservation;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@lombok.Getter
@lombok.Setter
@lombok.NoArgsConstructor
@lombok.AllArgsConstructor
public class ReservationRequest {
        private Long salleId;
        private TypeReservation typeReservation;
        private LocalDate date;
        private LocalTime heureDebut;
        private LocalTime heureFin;
        private LocalDate dateDebut;
        private LocalDate dateFin;
        private String frequence;
        private List<String> jours;
        private Long anneeUniversitaireId;
        private Integer nombreParticipants;
        private String motif;
        private TypeActivite typeActivite;
        private List<Long> equipementIds;
        private List<Long> classeIds;
        private Long clubId;
}
