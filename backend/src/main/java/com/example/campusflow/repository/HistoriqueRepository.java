package com.example.campusflow.repository;

import com.example.campusflow.entity.Historique;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoriqueRepository extends JpaRepository<Historique, Long> {
	List<Historique> findByActionStartingWithOrderByDateActionDesc(String prefix);
	boolean existsByAction(String action);
	boolean existsByActionAndNouvelleValeur(String action, String nouvelleValeur);
	boolean existsByActionAndNouvelleValeurStartingWith(String action, String prefix);
}
