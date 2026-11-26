package sn.uasz.demarches.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record ProcedureRequest(
        @NotBlank String code,
        @NotBlank String libelle,
        @NotBlank String serviceCompetent,
        String description,
        List<String> etapes,
        List<String> piecesRequises,
        @Min(1) int delaiJours,
        Boolean active
) {}
