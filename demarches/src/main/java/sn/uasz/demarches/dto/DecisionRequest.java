package sn.uasz.demarches.dto;

import jakarta.validation.constraints.NotNull;
import sn.uasz.demarches.model.StatutDossier;

/** decision = ACCEPTE, REFUSE ou A_COMPLETER. Le motif est obligatoire sauf pour ACCEPTE. */
public record DecisionRequest(
        @NotNull StatutDossier decision,
        String motif
) {}