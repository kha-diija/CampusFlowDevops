package com.example.campusflow.service;

import com.example.campusflow.dto.LoginRequest;
import com.example.campusflow.dto.LoginResponse;
import com.example.campusflow.dto.UserResponse;
import com.example.campusflow.entity.Utilisateur;
import com.example.campusflow.entity.Etudiant;
import com.example.campusflow.repository.ClubAssociationRepository;
import com.example.campusflow.repository.UtilisateurRepository;
import com.example.campusflow.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UtilisateurRepository utilisateurRepository;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final ClubAssociationRepository clubRepository;

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        Utilisateur utilisateur = utilisateurRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou mot de passe incorrect"));

        if (!Boolean.TRUE.equals(utilisateur.getActif())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Compte désactivé");
        }

        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password()));
        } catch (BadCredentialsException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou mot de passe incorrect");
        } catch (DisabledException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Compte désactivé");
        }

        if (!responsabiliteValide(utilisateur)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "Connexion refusée : cet étudiant ne possède aucune responsabilité active.");
        }

        String token = jwtService.generateToken(utilisateur.getEmail(), utilisateur.getId(), utilisateur.getRole().name());
        return new LoginResponse(token, "Bearer", toResponse(utilisateur));
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {
        Utilisateur utilisateur = utilisateurRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable"));
        return toResponse(utilisateur);
    }

    public UserResponse toResponse(Utilisateur utilisateur) {
        return new UserResponse(
            utilisateur.getId(), utilisateur.getNom(), utilisateur.getPrenom(),
            utilisateur.getEmail(), utilisateur.getRole(), utilisateur.getActif(),
            utilisateur instanceof Etudiant etudiant && Boolean.TRUE.equals(etudiant.getResponsableClasse())
                && !etudiant.getClasses().isEmpty(),
            utilisateur instanceof Etudiant etudiant && !clubRepository.findByPresidentIdAndActifTrue(etudiant.getId()).isEmpty());
    }

    private boolean responsabiliteValide(Utilisateur utilisateur) {
        if (!(utilisateur instanceof Etudiant etudiant)) return true;
        boolean responsableClasseValide = Boolean.TRUE.equals(etudiant.getResponsableClasse())
            && !etudiant.getClasses().isEmpty();
        return responsableClasseValide || !clubRepository.findByPresidentIdAndActifTrue(etudiant.getId()).isEmpty();
    }
}
