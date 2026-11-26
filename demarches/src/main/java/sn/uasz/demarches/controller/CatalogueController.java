package sn.uasz.demarches.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import sn.uasz.demarches.dto.ProcedureDto;
import sn.uasz.demarches.repository.ProcedureRepository;

import java.util.List;

/** Catalogue public des demarches administratives de l'UASZ (accessible a tous). */
@RestController
@RequestMapping("/api/catalogue")
public class CatalogueController {

    private final ProcedureRepository procedureRepo;

    public CatalogueController(ProcedureRepository procedureRepo) {
        this.procedureRepo = procedureRepo;
    }

    @GetMapping
    public List<ProcedureDto> listerActives() {
        return procedureRepo.findByActiveTrueOrderByLibelleAsc().stream()
                .map(ProcedureDto::depuis)
                .toList();
    }
}
