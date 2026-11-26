package sn.uasz.demarches.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

public record CreerDossierRequest(
        @NotBlank String typeDemande,
        LocalDate dateLimite,
        String commentaireEtudiant,
        Boolean consentementCdp
) {}
