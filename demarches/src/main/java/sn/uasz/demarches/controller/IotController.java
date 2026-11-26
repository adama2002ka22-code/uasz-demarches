package sn.uasz.demarches.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import sn.uasz.demarches.model.MesureIot;
import sn.uasz.demarches.model.TicketGuichet;
import sn.uasz.demarches.model.Utilisateur;
import sn.uasz.demarches.repository.MesureIotRepository;
import sn.uasz.demarches.repository.TicketGuichetRepository;
import sn.uasz.demarches.service.DossierService;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Module IoT & File d'attente intelligente (guichet Scolarite + capteurs salle d'archives).
 * Les mesures simulees sont explicitement marquees simule=true conformement au cahier des charges.
 */
@RestController
@RequestMapping("/api/iot")
public class IotController {

    private final MesureIotRepository mesureRepo;
    private final TicketGuichetRepository ticketRepo;
    private final DossierService dossierService;
    private final Random random = new Random();

    public IotController(MesureIotRepository mesureRepo,
                         TicketGuichetRepository ticketRepo,
                         DossierService dossierService) {
        this.mesureRepo = mesureRepo;
        this.ticketRepo = ticketRepo;
        this.dossierService = dossierService;
    }

    public record MesureRequest(
            String capteur,
            Boolean simule,
            int personnesEnAttente,
            int guichetsOuverts,
            double temperatureArchives,
            double humiditeArchives
    ) {}

    public record NouveauTicketRequest(String service) {}

    @GetMapping("/etat")
    public Map<String, Object> etatDirect() {
        MesureIot derniere = mesureRepo.findTopByOrderByDateMesureDesc().orElseGet(() -> {
            MesureIot m = new MesureIot();
            m.setCapteur("SIMULATEUR-UASZ-01");
            m.setSimule(true);
            m.setPersonnesEnAttente(6);
            m.setGuichetsOuverts(2);
            m.setTemperatureArchives(24.8);
            m.setHumiditeArchives(54.0);
            return mesureRepo.save(m);
        });

        List<TicketGuichet> enAttente = ticketRepo.findByStatutOrderByIdAsc("EN_ATTENTE");
        TicketGuichet enCours = ticketRepo.findFirstByStatutOrderByIdDesc("APPELE").orElse(null);

        int totalFile = Math.max(derniere.getPersonnesEnAttente(), enAttente.size());
        int guichets = Math.max(1, derniere.getGuichetsOuverts());
        int attenteMinutes = Math.max(2, Math.round((totalFile * 3.5f) / guichets));
        boolean alerteArchives = derniere.getTemperatureArchives() > 28.0 || derniere.getHumiditeArchives() > 65.0;

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("simule", derniere.isSimule());
        res.put("capteur", derniere.getCapteur());
        res.put("dateMesure", derniere.getDateMesure());
        res.put("personnesEnAttente", totalFile);
        res.put("guichetsOuverts", guichets);
        res.put("tempsAttenteEstimeMin", attenteMinutes);
        res.put("temperatureArchives", derniere.getTemperatureArchives());
        res.put("humiditeArchives", derniere.getHumiditeArchives());
        res.put("alerteArchives", alerteArchives);
        res.put("ticketAppele", enCours);
        res.put("ticketsEnAttente", enAttente);
        return res;
    }

    @PostMapping("/mesures")
    public MesureIot enregistrerMesure(@RequestBody MesureRequest req) {
        MesureIot m = new MesureIot();
        m.setCapteur(req.capteur() == null || req.capteur().isBlank() ? "CAPTEUR-UASZ" : req.capteur());
        m.setSimule(req.simule() == null || req.simule());
        m.setPersonnesEnAttente(Math.max(0, req.personnesEnAttente()));
        m.setGuichetsOuverts(Math.max(1, req.guichetsOuverts()));
        m.setTemperatureArchives(req.temperatureArchives());
        m.setHumiditeArchives(req.humiditeArchives());
        m.setDateMesure(LocalDateTime.now());
        return mesureRepo.save(m);
    }

    @PostMapping("/simuler")
    public Map<String, Object> simulerMesure() {
        int pers = 2 + random.nextInt(16);
        double temp = Math.round((22.0 + random.nextDouble() * 9.0) * 10.0) / 10.0;
        double hum = Math.round((45.0 + random.nextDouble() * 26.0) * 10.0) / 10.0;
        MesureIot m = new MesureIot();
        m.setCapteur("SIMULATEUR-UASZ-01");
        m.setSimule(true);
        m.setPersonnesEnAttente(pers);
        m.setGuichetsOuverts(pers > 10 ? 3 : 2);
        m.setTemperatureArchives(temp);
        m.setHumiditeArchives(hum);
        m.setDateMesure(LocalDateTime.now());
        mesureRepo.save(m);
        return etatDirect();
    }

    @PostMapping("/tickets")
    public TicketGuichet prendreTicket(@RequestBody(required = false) NouveauTicketRequest req, Authentication auth) {
        Utilisateur u = dossierService.utilisateur(auth.getName());
        long next = ticketRepo.count() + 1;
        TicketGuichet t = new TicketGuichet();
        t.setNumero(String.format("A-%03d", next));
        t.setService(req != null && req.service() != null && !req.service().isBlank()
                ? req.service() : "Scolarité Centrale");
        t.setEtudiantNom(u.getNom());
        t.setEtudiantMatricule(u.getMatricule());
        t.setStatut("EN_ATTENTE");
        return ticketRepo.save(t);
    }

    @PostMapping("/tickets/appeler")
    public Map<String, Object> appelerSuivant() {
        ticketRepo.findFirstByStatutOrderByIdDesc("APPELE").ifPresent(actuel -> {
            actuel.setStatut("TERMINE");
            ticketRepo.save(actuel);
        });
        List<TicketGuichet> attente = ticketRepo.findByStatutOrderByIdAsc("EN_ATTENTE");
        if (!attente.isEmpty()) {
            TicketGuichet suivant = attente.get(0);
            suivant.setStatut("APPELE");
            suivant.setGuichet(1 + random.nextInt(2));
            ticketRepo.save(suivant);
        }
        return etatDirect();
    }
}
