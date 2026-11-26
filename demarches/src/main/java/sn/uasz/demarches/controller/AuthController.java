package sn.uasz.demarches.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import sn.uasz.demarches.dto.AuthResponse;
import sn.uasz.demarches.dto.LoginRequest;
import sn.uasz.demarches.model.Utilisateur;
import sn.uasz.demarches.repository.UtilisateurRepository;
import sn.uasz.demarches.security.JwtService;

import java.util.Map;

/**
 * Authentification directe basee sur le registre officiel de l'administration :
 * - Pas d'inscription publique libre.
 * - Les etudiants se connectent avec leur e-mail institutionnel et leur numero de carte etudiant (ou mot de passe personnalise).
 * - Les agents et administrateurs se connectent avec leur e-mail et mot de passe.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UtilisateurRepository repo;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    public AuthController(UtilisateurRepository repo, PasswordEncoder encoder, JwtService jwtService) {
        this.repo = repo;
        this.encoder = encoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public void registerFerme() {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "L'inscription libre est fermée. Connectez-vous avec votre e-mail institutionnel et votre numéro de carte étudiant.");
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        String identifiant = req.email().trim().toLowerCase();
        Utilisateur u = repo.findByEmail(identifiant)
                .or(() -> repo.findByMatricule(req.email().trim().toUpperCase()))
                .filter(user -> encoder.matches(req.motDePasse().trim(), user.getMotDePasse()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "E-mail ou numéro de carte / mot de passe incorrect"));
        if (!u.isActif()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Ce compte a été désactivé par l'administration");
        }
        return reponse(u);
    }

    public record ChangerMotDePasseRequest(
            @NotBlank String ancienMotDePasse,
            @NotBlank @Size(min = 8) String nouveauMotDePasse
    ) {}

    @PostMapping("/mot-de-passe")
    public Map<String, Object> changerMotDePasse(@Valid @RequestBody ChangerMotDePasseRequest req,
                                                 Authentication auth) {
        if (auth == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Connexion requise");
        }
        Utilisateur u = repo.findByEmail(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur inconnu"));
        if (!encoder.matches(req.ancienMotDePasse().trim(), u.getMotDePasse())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mot de passe actuel incorrect");
        }
        u.setMotDePasse(encoder.encode(req.nouveauMotDePasse().trim()));
        repo.save(u);
        return Map.of("ok", true, "message", "Mot de passe mis à jour");
    }

    private AuthResponse reponse(Utilisateur u) {
        String token = jwtService.generateToken(u.getEmail(), u.getRole().name());
        return new AuthResponse(
                token,
                u.getNom(),
                u.getEmail(),
                u.getRole().name(),
                u.getMatricule(),
                u.getFiliere(),
                u.getNiveau(),
                u.getServiceAffecte()
        );
    }
}
