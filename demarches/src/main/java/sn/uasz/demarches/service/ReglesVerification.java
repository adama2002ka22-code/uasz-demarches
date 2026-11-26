package sn.uasz.demarches.service;

import org.springframework.stereotype.Service;
import sn.uasz.demarches.model.Dossier;
import sn.uasz.demarches.model.Piece;
import sn.uasz.demarches.model.Procedure;
import sn.uasz.demarches.repository.ProcedureRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Regles metier dynamiques alimentees par le catalogue de procedures en base (administrable sans code).
 */
@Service
public class ReglesVerification {

    private final ProcedureRepository procedureRepo;

    public ReglesVerification(ProcedureRepository procedureRepo) {
        this.procedureRepo = procedureRepo;
    }

    public Map<String, List<String>> typesDemande() {
        Map<String, List<String>> map = new LinkedHashMap<>();
        for (Procedure p : procedureRepo.findByActiveTrueOrderByLibelleAsc()) {
            map.put(p.getCode(), p.listePiecesRequises());
        }
        return map;
    }

    public Optional<Procedure> trouverProcedure(String code) {
        return procedureRepo.findByCode(code);
    }

    public boolean typeValide(String type) {
        return procedureRepo.findByCode(type).filter(Procedure::isActive).isPresent();
    }

    public List<String> requises(String type) {
        return procedureRepo.findByCode(type)
                .map(Procedure::listePiecesRequises)
                .orElse(List.of());
    }

    public List<String> manquantes(Dossier dossier) {
        Set<String> fournies = dossier.getPieces().stream()
                .map(Piece::getTypePiece)
                .collect(Collectors.toSet());
        return requises(dossier.getTypeDemande()).stream()
                .filter(type -> !fournies.contains(type))
                .toList();
    }
}
