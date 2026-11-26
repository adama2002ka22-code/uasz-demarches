package sn.uasz.demarches.dto;

public record AuthResponse(
        String token,
        String nom,
        String email,
        String role,
        String matricule,
        String filiere,
        String niveau,
        String serviceAffecte
) {}
