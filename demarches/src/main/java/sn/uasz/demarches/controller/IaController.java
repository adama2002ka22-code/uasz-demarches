package sn.uasz.demarches.controller;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import sn.uasz.demarches.model.ConnaissanceIa;
import sn.uasz.demarches.repository.ConnaissanceIaRepository;
import sn.uasz.demarches.service.ChatbotService;
import sn.uasz.demarches.service.IaAnalyseAvanceeService;
import sn.uasz.demarches.service.IaOrientationService;

import java.util.List;
import java.util.Map;

/** Endpoints IA : orientation supervisée (ML), Chatbot UASZ, estimation délai, pilotage & audit. */
@RestController
@RequestMapping("/api/ia")
public class IaController {

    private final IaOrientationService ia;
    private final ChatbotService chatbot;
    private final ConnaissanceIaRepository connaissanceRepo;
    private final IaAnalyseAvanceeService analyseAvancee;

    public IaController(IaOrientationService ia,
                        ChatbotService chatbot,
                        ConnaissanceIaRepository connaissanceRepo,
                        IaAnalyseAvanceeService analyseAvancee) {
        this.ia = ia;
        this.chatbot = chatbot;
        this.connaissanceRepo = connaissanceRepo;
        this.analyseAvancee = analyseAvancee;
    }

    public record TexteRequest(String texte) {}
    public record ChatRequest(String message, String derniereDemarche) {}
    public record SeuilRequest(Double seuil) {}
    public record ConnaissanceRequest(String motsCles, String reponse, String categorie) {}

    @PostMapping("/orienter")
    public IaOrientationService.PredictionResult orienter(@RequestBody TexteRequest req) {
        String texte = req == null ? "" : req.texte();
        IaOrientationService.PredictionResult res = ia.orienter(texte);
        if (texte != null && !texte.isBlank()) {
            Integer delai = res.categorie() != null
                    ? analyseAvancee.estimerDelaiPourDemande(res.categorie()).delaiEstimeJours()
                    : null;
            String decision = res.categorie() == null ? "hors-vocabulaire"
                    : (res.verificationHumaineRequise() ? "agent" : "automatique");
            analyseAvancee.enregistrerAudit(
                    "ORIENTATION",
                    texte,
                    res.categorie(),
                    res.serviceCompetent(),
                    res.confiance(),
                    decision,
                    delai,
                    null
            );
        }
        return res;
    }

    @GetMapping("/estimer-delai")
    public IaAnalyseAvanceeService.DelaiEstimationDto estimerDelai(@RequestParam String typeDemande) {
        return analyseAvancee.estimerDelaiPourDemande(typeDemande);
    }

    @GetMapping("/pilotage")
    public IaAnalyseAvanceeService.PilotageIaDto pilotage() {
        return analyseAvancee.calculerPilotage();
    }

    @PostMapping("/chat")
    public ChatbotService.ChatResponse chat(@RequestBody ChatRequest req) {
        return chatbot.repondre(req == null ? "" : req.message(), req == null ? null : req.derniereDemarche());
    }

    @GetMapping("/metriques")
    public Object metriques() {
        JsonNode node = ia.metriques();
        return node != null ? node : Map.of("info", "Métriques indisponibles");
    }

    @GetMapping("/seuil")
    public Map<String, Object> getSeuil() {
        return Map.of("seuil", ia.getSeuilConfiance());
    }

    @PostMapping("/seuil")
    public Map<String, Object> setSeuil(@RequestBody SeuilRequest req) {
        if (req == null || req.seuil() == null || req.seuil() < 0.25 || req.seuil() > 0.95) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le seuil doit être compris entre 0.25 et 0.95");
        }
        ia.setSeuilConfiance(req.seuil());
        return Map.of("seuil", ia.getSeuilConfiance());
    }

    @GetMapping("/connaissances")
    public List<ConnaissanceIa> listerConnaissances() {
        return connaissanceRepo.findAllByOrderByDateCreationDesc();
    }

    @PostMapping("/connaissances")
    public ConnaissanceIa ajouterConnaissance(@RequestBody ConnaissanceRequest req) {
        if (req == null || req.motsCles() == null || req.motsCles().isBlank()
                || req.reponse() == null || req.reponse().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mots-clés et réponse sont obligatoires");
        }
        ConnaissanceIa c = new ConnaissanceIa();
        c.setMotsCles(req.motsCles().trim());
        c.setReponse(req.reponse().trim());
        c.setCategorie(req.categorie() == null || req.categorie().isBlank() ? "Personnalisé Admin" : req.categorie().trim());
        return connaissanceRepo.save(c);
    }

    @DeleteMapping("/connaissances/{id}")
    public void supprimerConnaissance(@PathVariable Long id) {
        connaissanceRepo.deleteById(id);
    }
}
