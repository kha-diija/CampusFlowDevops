package com.example.campusflow.security;

import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.repository.ClubAssociationRepository;
import com.example.campusflow.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;
    private final ClubAssociationRepository clubRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Utilisateur utilisateur = utilisateurRepository.findByEmail(email)
            .orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable"));
        boolean responsibilityValid = !(utilisateur instanceof Etudiant etudiant)
            || (Boolean.TRUE.equals(etudiant.getResponsableClasse()) && !etudiant.getClasses().isEmpty())
            || !clubRepository.findByPresidentIdAndActifTrue(etudiant.getId()).isEmpty();
        return new CustomUserDetails(utilisateur, responsibilityValid);
    }
}
