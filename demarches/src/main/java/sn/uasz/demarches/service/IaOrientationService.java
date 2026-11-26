package sn.uasz.demarches.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Moteur d'orientation IA chargeant le modele TF-IDF + Regression Logistique entraine par scikit-learn
 * (demarches/src/main/resources/ml/orientation_model.json).
 * Garantit un fonctionnement fiable meme sans lancer le microservice Python separement.
 */
@Service
public class IaOrientationService {

    private static final Pattern TOKEN_PATTERN = Pattern.compile("(?u)\\b\\w\\w+\\b");
    private volatile double seuilConfiance = 0.45;

    private final ObjectMapper objectMapper;

    private List<String> classes = List.of();
    private Map<String, String> services = Map.of();
    private Map<String, Integer> vocabulary = Map.of();
    private double[] idf = new double[0];
    private double[][] coef = new double[0][0];
    private double[] intercept = new double[0];
    private JsonNode evaluationNode;
    private boolean modeleCharge = false;

    public IaOrientationService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void chargerModele() {
        try {
            ClassPathResource res = new ClassPathResource("ml/orientation_model.json");
            if (!res.exists()) return;
            try (InputStream is = res.getInputStream()) {
                JsonNode root = objectMapper.readTree(is);
                classes = new ArrayList<>();
                root.path("classes").forEach(n -> classes.add(n.asText()));

                services = new LinkedHashMap<>();
                root.path("services").fields().forEachRemaining(e -> services.put(e.getKey(), e.getValue().asText()));

                vocabulary = new HashMap<>();
                root.path("vocabulary").fields().forEachRemaining(e -> vocabulary.put(e.getKey(), e.getValue().asInt()));

                JsonNode idfNode = root.path("idf");
                idf = new double[idfNode.size()];
                for (int i = 0; i < idfNode.size(); i++) idf[i] = idfNode.get(i).asDouble();

                JsonNode coefNode = root.path("coef");
                coef = new double[coefNode.size()][];
                for (int i = 0; i < coefNode.size(); i++) {
                    JsonNode row = coefNode.get(i);
                    coef[i] = new double[row.size()];
                    for (int j = 0; j < row.size(); j++) coef[i][j] = row.get(j).asDouble();
                }

                JsonNode intNode = root.path("intercept");
                intercept = new double[intNode.size()];
                for (int i = 0; i < intNode.size(); i++) intercept[i] = intNode.get(i).asDouble();

                evaluationNode = root.path("evaluation");
                modeleCharge = !classes.isEmpty() && coef.length == classes.size();
            }
        } catch (Exception ignored) {
            modeleCharge = false;
        }
    }

    public record AlternativePrediction(String categorie, String service, double probabilite) {}

    public record PredictionResult(
            String categorie,
            String serviceCompetent,
            double confiance,
            boolean verificationHumaineRequise,
            List<AlternativePrediction> alternatives,
            String source
    ) {}

    public PredictionResult orienter(String texte) {
        if (!modeleCharge || texte == null || texte.isBlank()) {
            return new PredictionResult(
                    null, "Scolarité Centrale", 0.0, true, List.of(), "modele-indisponible");
        }

        // 1. Tokenisation unigrammes + bigrammes (normalisation accents = strip_accents='unicode')
        String sansAccents = Normalizer.normalize(texte, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.FRENCH);
        List<String> mots = new ArrayList<>();
        Matcher m = TOKEN_PATTERN.matcher(sansAccents);
        while (m.find()) mots.add(m.group());

        Map<Integer, Integer> counts = new HashMap<>();
        for (int i = 0; i < mots.size(); i++) {
            Integer idx1 = vocabulary.get(mots.get(i));
            if (idx1 != null) counts.merge(idx1, 1, Integer::sum);
            if (i + 1 < mots.size()) {
                Integer idx2 = vocabulary.get(mots.get(i) + " " + mots.get(i + 1));
                if (idx2 != null) counts.merge(idx2, 1, Integer::sum);
            }
        }

        if (counts.isEmpty()) {
            return new PredictionResult(
                    null, "Scolarité Centrale", 0.0, true, List.of(), "hors-vocabulaire");
        }

        // 2. TF-IDF avec sublinear_tf=True et normalisation L2
        Map<Integer, Double> tfidf = new HashMap<>();
        double normSq = 0.0;
        for (Map.Entry<Integer, Integer> e : counts.entrySet()) {
            int idx = e.getKey();
            double tf = 1.0 + Math.log(e.getValue());
            double val = tf * idf[idx];
            tfidf.put(idx, val);
            normSq += val * val;
        }
        double norm = Math.sqrt(normSq);
        if (norm > 0) {
            for (Map.Entry<Integer, Double> e : tfidf.entrySet()) {
                e.setValue(e.getValue() / norm);
            }
        }

        // 3. Scores lineaires + Softmax
        double[] logits = new double[classes.size()];
        double maxLogit = Double.NEGATIVE_INFINITY;
        for (int c = 0; c < classes.size(); c++) {
            double score = intercept[c];
            double[] w = coef[c];
            for (Map.Entry<Integer, Double> e : tfidf.entrySet()) {
                score += w[e.getKey()] * e.getValue();
            }
            logits[c] = score;
            if (score > maxLogit) maxLogit = score;
        }

        double sumExp = 0.0;
        double[] probs = new double[classes.size()];
        for (int c = 0; c < classes.size(); c++) {
            probs[c] = Math.exp(logits[c] - maxLogit);
            sumExp += probs[c];
        }
        for (int c = 0; c < classes.size(); c++) probs[c] /= sumExp;

        List<AlternativePrediction> alts = new ArrayList<>();
        for (int c = 0; c < classes.size(); c++) {
            String cat = classes.get(c);
            double p = Math.round(probs[c] * 10000.0) / 10000.0;
            alts.add(new AlternativePrediction(cat, services.getOrDefault(cat, "Scolarité Centrale"), p));
        }
        alts.sort(Comparator.comparingDouble(AlternativePrediction::probabilite).reversed());

        AlternativePrediction best = alts.get(0);
        return new PredictionResult(
                best.categorie(),
                best.service(),
                best.probabilite(),
                best.probabilite() < seuilConfiance,
                alts.subList(0, Math.min(3, alts.size())),
                "sklearn-tfidf-logreg"
        );
    }

    public double getSeuilConfiance() {
        return seuilConfiance;
    }

    public void setSeuilConfiance(double seuil) {
        this.seuilConfiance = Math.round(seuil * 100.0) / 100.0;
    }

    public JsonNode metriques() {
        return evaluationNode;
    }
}
