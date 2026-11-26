package sn.uasz.demarches.dto;

import sn.uasz.demarches.model.Procedure;

import java.util.List;

public record ProcedureDto(
        Long id,
        String code,
        String libelle,
        String serviceCompetent,
        String description,
        List<String> etapes,
        List<String> piecesRequises,
        int delaiJours,
        boolean active
) {
    public static ProcedureDto depuis(Procedure p) {
        return new ProcedureDto(
                p.getId(),
                p.getCode(),
                p.getLibelle(),
                p.getServiceCompetent(),
                p.getDescription(),
                p.listeEtapes(),
                p.listePiecesRequises(),
                p.getDelaiJours(),
                p.isActive()
        );
    }
}
