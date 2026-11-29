package sn.uasz.demarches.service;

import org.springframework.stereotype.Service;
import sn.uasz.demarches.model.AuditIa;
import sn.uasz.demarches.model.Dossier;
import sn.uasz.demarches.model.Procedure;
import sn.uasz.demarches.model.StatutDossier;
import sn.uasz.demarches.repository.AuditIaRepository;
import sn.uasz.demarches.repository.DossierRepository;
import sn.uasz.demarches.repository.ProcedureRepository;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Briques ML & gouvernance avancees (inspirees du pipeline TP ML Universite) :
 * 1. Prediction prudente du delai (quantile ~80 % selon procedure, pieces manquantes et charge service)
 * 2. Detection d'anomalies (doublon 30 j, depot nocturne < 6h, pieces bloquees, incoherence texte/demarche)
 * 3. Prevision des pics de charge, audit d'equite par UFR et journal d'audit anonymise
 */
@Service
public class IaAnalyseAvanceeService {

    private static final Set<String> DEMARCHES_PRUDENTES = Set.of(
            "BOURSE", "AIDE_SOCIALE", "RECLAMATION_NOTE", "CONVENTION_STAGE"
    );

    private final DossierRepository dossierRepo;
    private final ProcedureRepository procedureRepo;
    private final ReglesVerification regles;
    private final IaOrientationService iaOrientation;
    private final AuditIaRepository auditRepo;

    public IaAnalyseAvanceeService(DossierRepository dossierRepo,
                                   ProcedureRepository procedureRepo,
                                   ReglesVerification regles,
                                   IaOrientationService iaOrientation,
                                   AuditIaRepository auditRepo) {
        this.dossierRepo = dossierRepo;
        this.procedureRepo = procedureRepo;
        this.regles = regles;
        this.iaOrientation = iaOrientation;
        this.auditRepo = auditRepo;
    }

    public record AnomalieResult(boolean detectee, int score, String motif) {}

    public record DelaiEstimationDto(
            String typeDemande,
            String libelleDemande,
            String serviceCompetent,
            int delaiHabituelJours,
            int delaiEstimeJours,
            long dossiersEnAttenteService,
            String niveauCharge,
            String explication
    ) {}

    public record ChargeServiceDto(
            String service,
            long dossiersOuverts,
            double delaiEstimeMoyen,
            boolean surcharge
    ) {}

    public record PrevisionChargeDto(
            long dossiersOuverts,
            double moyenneJour30j,
            double previsionDemain,
            double seuilAlertePic,
            boolean alertePic,
            List<ChargeServiceDto> chargeParService
    ) {}

    public record EquiteUfrDto(
            String ufr,
            long totalDossiers,
            double tauxValidePct,
            double delaiEstimeMoyen,
            long nbAnomalies
    ) {}

    public record AnomalieDossierDto(
            Long dossierId,
            String libelleDemande,
            String serviceCompetent,
            String ufr,
            int scoreAnomalie,
            String motifAnomalie,
            String statut
    ) {}

    public record AuditIaDto(
            Long id,
            LocalDateTime horodatage,
            String source,
            String texteTronque,
            String categoriePredite,
            String serviceCompetent,
            double confiance,
            String decision,
            Integer delaiEstimeJours,
            String ufr
    ) {}

    public record PilotageIaDto(
            PrevisionChargeDto previsionCharge,
            List<EquiteUfrDto> equiteParUfr,
            List<AnomalieDossierDto> anomaliesActives,
            List<AuditIaDto> journalAudit
    ) {}

    // ---------- 1. Prediction prudente du delai ----------

    public DelaiEstimationDto estimerDelaiPourDemande(String typeDemande) {
        Procedure proc = procedureRepo.findByCode(typeDemande).orElse(null);
        String libelle = proc != null ? proc.getLibelle() : typeDemande;
        String service = proc != null ? proc.getServiceCompetent() : "Scolarité Centrale";
        int base = proc != null ? proc.getDelaiJours() : 3;

        long enAttente = compterOuvertsParService(service);
        int ajustCharge = ajustementCharge(enAttente);
        int margePrudence = DEMARCHES_PRUDENTES.contains(typeDemande) ? 1 : 0;
        int estime = Math.max(1, base + ajustCharge + margePrudence);

        String niveau = enAttente >= 6 ? "Élevée" : (enAttente >= 3 ? "Modérée" : "Normale");
        String explication;
        if ("CERTIFICAT_SCOLARITE".equals(typeDemande) && enAttente < 4) {
            explication = "Validation automatique instantanée si toutes les pièces sont jointes (1 j max hors pic).";
        } else if (ajustCharge > 0) {
            explication = "Inclut +" + ajustCharge + " j liés à la file actuelle du service (" + enAttente + " dossier(s) en cours).";
        } else {
            explication = "Estimation prudente (quantile 80 %) incluant le contrôle du service " + service + ".";
        }

        return new DelaiEstimationDto(
                typeDemande, libelle, service, base, estime, enAttente, niveau, explication
        );
    }

    public int estimerDelaiDossier(Dossier d, Procedure proc, int piecesManquantes, long chargeService) {
        int base = proc != null ? proc.getDelaiJours() : 3;
        if (d.getStatut() == StatutDossier.ACCEPTE || d.getStatut() == StatutDossier.REFUSE) {
            if (d.getDateDepot() != null && d.getDateDecision() != null) {
                long heures = Math.max(0, Duration.between(d.getDateDepot(), d.getDateDecision()).toHours());
                return heures < 12 ? 0 : (int) Math.max(1, Math.round(heures / 24.0));
            }
            return base;
        }
        int penalitePieces = Math.min(6, piecesManquantes * 2);
        int ajustCharge = ajustementCharge(chargeService);
        int margePrudence = DEMARCHES_PRUDENTES.contains(d.getTypeDemande()) ? 1 : 0;
        return Math.max(1, base + penalitePieces + ajustCharge + margePrudence);
    }

    public long compterOuvertsParService(String service) {
        if (service == null || service.isBlank()) return 0;
        return dossierRepo.findAllByOrderByDateDepotDesc().stream()
                .filter(d -> estOuvert(d.getStatut()))
                .filter(d -> service.equals(d.getServiceCompetent()))
                .count();
    }

    // ---------- 2. Detection d'anomalies (score 0-100) ----------

    public AnomalieResult evaluerAnomalie(Dossier d, int piecesManquantes) {
        List<Dossier> dossiersEtudiant = d.getEtudiant() != null
                ? dossierRepo.findByEtudiantIdOrderByDateDepotDesc(d.getEtudiant().getId())
                : List.of();
        return evaluerAnomalie(d, piecesManquantes, dossiersEtudiant);
    }

    public AnomalieResult evaluerAnomalie(Dossier d, int piecesManquantes, List<Dossier> dossiersEtudiant) {
        if (d.getStatut() == StatutDossier.ACCEPTE || d.getStatut() == StatutDossier.REFUSE) {
            return new AnomalieResult(false, 0, null);
        }

        int score = 0;
        List<String> motifs = new ArrayList<>();

        // Signal 1 : depot nocturne inhabituel (< 6h du matin)
        if (d.getDateDepot() != null && d.getDateDepot().getHour() < 6) {
            score += 45;
            motifs.add("Dépôt nocturne inhabituel (" + String.format("%02dh%02d", d.getDateDepot().getHour(), d.getDateDepot().getMinute()) + ")");
        }

        // Signal 2 : doublon potentiel sur 30 jours (meme etudiant, meme demarche)
        if (d.getDateDepot() != null && dossiersEtudiant != null) {
            boolean doublon = dossiersEtudiant.stream()
                    .filter(autre -> !Objects.equals(autre.getId(), d.getId()))
                    .filter(autre -> Objects.equals(autre.getTypeDemande(), d.getTypeDemande()))
                    .anyMatch(autre -> autre.getDateDepot() != null
                            && Math.abs(Duration.between(autre.getDateDepot(), d.getDateDepot()).toDays()) <= 30);
            if (doublon) {
                score += 45;
                motifs.add("Demande similaire récente (< 30 j)");
            }
        }

        // Signal 3 : dossier tres incomplet bloque depuis plus de 2 jours
        if (piecesManquantes >= 2 && d.getDateDepot() != null
                && Duration.between(d.getDateDepot(), LocalDateTime.now()).toDays() >= 2) {
            score += 25;
            motifs.add(piecesManquantes + " pièces manquantes depuis > 2 j");
        }

        // Signal 4 : incoherence entre le commentaire et la demarche selectionnee
        String comm = d.getCommentaireEtudiant();
        if (comm != null && comm.trim().length() >= 20) {
            IaOrientationService.PredictionResult pred = iaOrientation.orienter(comm);
            if (pred.categorie() != null
                    && !pred.categorie().equals(d.getTypeDemande())
                    && pred.confiance() >= 0.72
                    && !(Set.of("BOURSE", "AIDE_SOCIALE").contains(pred.categorie())
                    && Set.of("BOURSE", "AIDE_SOCIALE").contains(d.getTypeDemande()))) {
                score += 30;
                motifs.add("Commentaire proche de « " + pred.categorie() + " » (" + Math.round(pred.confiance() * 100) + " %)");
            }
        }

        score = Math.min(100, score);
        boolean detectee = score >= 45;
        String motif = motifs.isEmpty() ? null : String.join(" · ", motifs);
        return new AnomalieResult(detectee, score, motif);
    }

    // ---------- 3. Journal d'audit IA anonymise ----------

    public void enregistrerAudit(String source,
                                 String texte,
                                 String categoriePredite,
                                 String serviceCompetent,
                                 double confiance,
                                 String decision,
                                 Integer delaiEstimeJours,
                                 String ufr) {
        AuditIa a = new AuditIa();
        a.setHorodatage(LocalDateTime.now());
        a.setSource(source);
        String propre = texte == null ? "" : texte.replaceAll("\\s+", " ").trim();
        a.setTexteTronque(propre.length() > 60 ? propre.substring(0, 57) + "..." : propre);
        a.setCategoriePredite(categoriePredite != null ? categoriePredite : "INCERTAINE");
        a.setServiceCompetent(serviceCompetent);
        a.setConfiance(Math.round(confiance * 1000.0) / 1000.0);
        a.setDecision(decision);
        a.setDelaiEstimeJours(delaiEstimeJours);
        a.setUfr(ufr);
        auditRepo.save(a);
    }

    // ---------- 4. Pilotage : prevision de charge, equite UFR, anomalies & audit ----------

    public PilotageIaDto calculerPilotage() {
        List<Dossier> tous = dossierRepo.findAllByOrderByDateDepotDesc();
        Map<String, Procedure> procs = new HashMap<>();
        procedureRepo.findAll().forEach(p -> procs.put(p.getCode(), p));

        Map<Long, List<Dossier>> parEtudiant = new HashMap<>();
        Map<String, Long> ouvertsParService = new LinkedHashMap<>();
        long dossiersOuverts = 0;
        long depots30j = 0;
        long depots7j = 0;
        LocalDateTime ilYa30j = LocalDateTime.now().minusDays(30);
        LocalDateTime ilYa7j = LocalDateTime.now().minusDays(7);

        for (Dossier d : tous) {
            if (d.getEtudiant() != null) {
                parEtudiant.computeIfAbsent(d.getEtudiant().getId(), k -> new ArrayList<>()).add(d);
            }
            if (estOuvert(d.getStatut())) {
                dossiersOuverts++;
                String srv = d.getServiceCompetent() != null ? d.getServiceCompetent() : "Scolarité Centrale";
                ouvertsParService.merge(srv, 1L, Long::sum);
            }
            if (d.getDateDepot() != null) {
                if (d.getDateDepot().isAfter(ilYa30j)) depots30j++;
                if (d.getDateDepot().isAfter(ilYa7j)) depots7j++;
            }
        }

        double moyenneJour30j = Math.round((depots30j / 30.0) * 100.0) / 100.0;
        double moyenneJour7j = depots7j / 7.0;
        // Prevision L+1 : lissage entre moyenne 7j et 30j avec facteur jour ouvré (+15 % lundi/mardi)
        int dow = LocalDate.now().plusDays(1).getDayOfWeek().getValue();
        double facteurJour = (dow == 1 || dow == 2) ? 1.15 : (dow >= 6 ? 0.55 : 1.0);
        double basePrevision = Math.max(0.2, 0.65 * moyenneJour7j + 0.35 * moyenneJour30j);
        double previsionDemain = Math.round(basePrevision * facteurJour * 100.0) / 100.0;
        double seuilAlerte = Math.round(Math.max(0.5, moyenneJour30j * 1.15) * 100.0) / 100.0;
        boolean alertePic = previsionDemain > seuilAlerte || dossiersOuverts >= 8;

        // Calcul par dossier pour equite UFR, anomalies et delais par service
        Map<String, List<Integer>> delaisParService = new LinkedHashMap<>();
        Map<String, long[]> ufrStats = new LinkedHashMap<>(); // [total, valides, anomalies]
        Map<String, List<Integer>> ufrDelais = new LinkedHashMap<>();
        List<AnomalieDossierDto> anomalies = new ArrayList<>();

        for (Dossier d : tous) {
            Procedure proc = procs.get(d.getTypeDemande());
            int manquantes = regles.manquantes(d).size();
            String srv = d.getServiceCompetent() != null ? d.getServiceCompetent() : "Scolarité Centrale";
            long chargeSrv = ouvertsParService.getOrDefault(srv, 0L);
            int delaiEst = estimerDelaiDossier(d, proc, manquantes, chargeSrv);
            if (estOuvert(d.getStatut())) {
                delaisParService.computeIfAbsent(srv, k -> new ArrayList<>()).add(delaiEst);
            }

            List<Dossier> histoEtu = d.getEtudiant() != null
                    ? parEtudiant.getOrDefault(d.getEtudiant().getId(), List.of())
                    : List.of();
            AnomalieResult anom = evaluerAnomalie(d, manquantes, histoEtu);
            String ufr = (d.getEtudiant() != null && d.getEtudiant().getUfr() != null && !d.getEtudiant().getUfr().isBlank())
                    ? d.getEtudiant().getUfr()
                    : "Non renseignée";

            long[] stats = ufrStats.computeIfAbsent(ufr, k -> new long[3]);
            stats[0]++;
            if (d.getStatut() == StatutDossier.ACCEPTE) stats[1]++;
            if (anom.detectee()) {
                stats[2]++;
                anomalies.add(new AnomalieDossierDto(
                        d.getId(),
                        proc != null ? proc.getLibelle() : d.getTypeDemande(),
                        srv,
                        ufr,
                        anom.score(),
                        anom.motif(),
                        d.getStatut().name()
                ));
            }
            ufrDelais.computeIfAbsent(ufr, k -> new ArrayList<>()).add(delaiEst);
        }

        List<ChargeServiceDto> chargeParService = new ArrayList<>();
        for (Map.Entry<String, Long> e : ouvertsParService.entrySet()) {
            List<Integer> list = delaisParService.getOrDefault(e.getKey(), List.of());
            double moy = list.isEmpty() ? 0.0
                    : Math.round(list.stream().mapToInt(Integer::intValue).average().orElse(0) * 10.0) / 10.0;
            chargeParService.add(new ChargeServiceDto(e.getKey(), e.getValue(), moy, e.getValue() >= 3));
        }
        chargeParService.sort(Comparator.comparingLong(ChargeServiceDto::dossiersOuverts).reversed());

        List<EquiteUfrDto> equite = new ArrayList<>();
        for (Map.Entry<String, long[]> e : ufrStats.entrySet()) {
            long[] st = e.getValue();
            double tauxValide = st[0] == 0 ? 0.0 : Math.round((st[1] * 1000.0) / st[0]) / 10.0;
            List<Integer> dl = ufrDelais.getOrDefault(e.getKey(), List.of());
            double moyDelai = dl.isEmpty() ? 0.0
                    : Math.round(dl.stream().mapToInt(Integer::intValue).average().orElse(0) * 10.0) / 10.0;
            equite.add(new EquiteUfrDto(e.getKey(), st[0], tauxValide, moyDelai, st[2]));
        }
        equite.sort(Comparator.comparingLong(EquiteUfrDto::totalDossiers).reversed());

        anomalies.sort(Comparator.comparingInt(AnomalieDossierDto::scoreAnomalie).reversed());
        List<AnomalieDossierDto> topAnomalies = anomalies.subList(0, Math.min(10, anomalies.size()));

        List<AuditIaDto> journal = auditRepo.findTop20ByOrderByHorodatageDesc().stream()
                .map(a -> new AuditIaDto(
                        a.getId(),
                        a.getHorodatage(),
                        a.getSource(),
                        a.getTexteTronque(),
                        a.getCategoriePredite(),
                        a.getServiceCompetent(),
                        a.getConfiance(),
                        a.getDecision(),
                        a.getDelaiEstimeJours(),
                        a.getUfr()
                ))
                .toList();

        return new PilotageIaDto(
                new PrevisionChargeDto(dossiersOuverts, moyenneJour30j, previsionDemain, seuilAlerte, alertePic, chargeParService),
                equite,
                topAnomalies,
                journal
        );
    }

    private boolean estOuvert(StatutDossier s) {
        return s == StatutDossier.RECU || s == StatutDossier.A_COMPLETER || s == StatutDossier.EN_EXAMEN;
    }

    private int ajustementCharge(long enAttente) {
        if (enAttente >= 7) return 2;
        if (enAttente >= 3) return 1;
        return 0;
    }
}
