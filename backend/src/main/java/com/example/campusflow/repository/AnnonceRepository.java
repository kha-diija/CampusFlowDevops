package com.example.campusflow.repository;

import com.example.campusflow.entity.Annonce;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnnonceRepository extends JpaRepository<Annonce, Long> {
    List<Annonce> findByDatePublicationLessThanEqualAndDateExpirationIsNullOrderByDatePublicationDesc(LocalDateTime now);
    List<Annonce> findByDatePublicationLessThanEqualAndDateExpirationAfterOrderByDatePublicationDesc(LocalDateTime now, LocalDateTime nowAgain);
    List<Annonce> findAllByOrderByDatePublicationDesc();
}
