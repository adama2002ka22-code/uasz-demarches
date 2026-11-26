package sn.uasz.demarches.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import sn.uasz.demarches.model.Dossier;
import sn.uasz.demarches.model.Procedure;
import sn.uasz.demarches.model.StatutDossier;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Genere un document PDF officiel A4 (attestation validee ou recepisse de depot)
 * avec QR Code vectoriel anti-fraude integre, sans dependance externe.
 */
@Service
public class PdfDocumentService {

    private static final DateTimeFormatter FMT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'a' HH:mm");
    private static final DateTimeFormatter FMT_JOUR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final QrCodeGenerator qr;
    private final ReglesVerification regles;

    @Value("${app.frontend.public-url:http://localhost:4200}")
    private String frontendPublicUrl;

    public PdfDocumentService(QrCodeGenerator qr, ReglesVerification regles) {
        this.qr = qr;
        this.regles = regles;
    }

    public byte[] genererPdf(Dossier d) {
        Procedure proc = regles.trouverProcedure(d.getTypeDemande()).orElse(null);
        String libelle = proc != null ? proc.getLibelle() : d.getTypeDemande();
        String service = d.getServiceCompetent() != null
                ? d.getServiceCompetent()
                : (proc != null ? proc.getServiceCompetent() : "Scolarite Centrale");
        boolean estValide = d.getStatut() == StatutDossier.ACCEPTE;
        String code = d.getCodeVerification() != null ? d.getCodeVerification() : ("UASZ-" + d.getId());
        String verifyUrl = frontendPublicUrl + "/verifier/" + code;

        StringBuilder s = new StringBuilder();

        // 1. Bandeau superieur bleu UASZ
        s.append("0.078 0.251 0.478 rg 0 742 595 100 re f\n");
        // Filet or
        s.append("0.851 0.467 0.024 rg 0 737 595 5 re f\n");

        // En-tete institutionnel
        text(s, "F2", 10, 48, 816, "REPUBLIQUE DU SENEGAL — MINISTERE DE L'ENSEIGNEMENT SUPERIEUR", 0.85, 0.90, 0.98);
        text(s, "F2", 18, 48, 790, "UNIVERSITE ASSANE SECK DE ZIGUINCHOR (UASZ)", 1, 1, 1);
        text(s, "F1", 11, 48, 766, "Portail Numerique des Demarches Administratives — " + service, 0.92, 0.95, 1);

        // 2. Titre du document
        String titreDoc = estValide
                ? "DOCUMENT ADMINISTRATIF OFFICIEL VALIDE"
                : "RECEPISSE OFFICIEL DE DEPOT DE DOSSIER";
        text(s, "F2", 16, 48, 696, titreDoc, 0.078, 0.251, 0.478);

        // Badge statut
        if (estValide) {
            s.append("0.863 0.988 0.906 rg 48 666 210 22 re f\n");
            text(s, "F2", 10, 58, 673, "STATUT : APPROUVE / AUTHENTIQUE", 0.082, 0.502, 0.239);
        } else {
            s.append("0.878 0.949 0.996 rg 48 666 240 22 re f\n");
            text(s, "F2", 10, 58, 673, "STATUT ACTUEL : " + d.getStatut().name(), 0.012, 0.412, 0.631);
        }

        // 3. Encadre d'informations principales
        s.append("0.965 0.973 0.988 rg 48 430 499 217 re f\n");
        s.append("0.82 0.86 0.92 RG 1 w 48 430 499 217 re S\n");

        int y = 626;
        y = champ(s, y, "Reference anti-fraude :", code);
        y = champ(s, y, "Numero de dossier :", "#" + d.getId());
        y = champ(s, y, "Demarche demandee :", libelle);
        y = champ(s, y, "Service competent :", service);
        String etudInfo = d.getEtudiant().getNom();
        if (d.getEtudiant().getMatricule() != null && !d.getEtudiant().getMatricule().isBlank()) {
            etudInfo += " (Carte : " + d.getEtudiant().getMatricule() + ")";
        }
        y = champ(s, y, "Beneficiaire (Etudiant) :", etudInfo);
        if (d.getEtudiant().getFiliere() != null && !d.getEtudiant().getFiliere().isBlank()) {
            String fil = (d.getEtudiant().getNiveau() != null ? d.getEtudiant().getNiveau() + " " : "")
                    + d.getEtudiant().getFiliere();
            y = champ(s, y, "Filiere / Niveau :", fil);
        }
        y = champ(s, y, "Date de depot :", d.getDateDepot() != null ? d.getDateDepot().format(FMT_DATE) : "-");
        if (d.getDateDecision() != null) {
            y = champ(s, y, "Date de decision :", d.getDateDecision().format(FMT_DATE));
        }
        if (d.getAgentDecisionNom() != null && !d.getAgentDecisionNom().isBlank()) {
            champ(s, y, "Valide / signe par :", d.getAgentDecisionNom());
        }

        // 4. Corps du document
        if (estValide) {
            text(s, "F1", 11, 48, 400,
                    "L'administration de l'Universite Assane Seck de Ziguinchor atteste que la demande", 0.1, 0.14, 0.2);
            text(s, "F1", 11, 48, 383,
                    "referencee ci-dessus a ete verifiee et officiellement approuvee par le service competent.", 0.1, 0.14, 0.2);
            text(s, "F1", 11, 48, 360,
                    "Le present document numerique fait foi et peut etre verifie a tout moment en scannant", 0.1, 0.14, 0.2);
            text(s, "F1", 11, 48, 343,
                    "le QR code ci-dessous ou en saisissant son code unique sur le portail public UASZ.", 0.1, 0.14, 0.2);
        } else {
            text(s, "F1", 11, 48, 400,
                    "Ce recepisse confirme l'enregistrement de votre dossier sur la plateforme de l'UASZ.", 0.1, 0.14, 0.2);
            text(s, "F1", 11, 48, 383,
                    "Il ne vaut pas validation finale. Suivez l'avancement en ligne ou via le QR code.", 0.1, 0.14, 0.2);
            if (d.getDateLimite() != null) {
                text(s, "F1", 11, 48, 360,
                        "Echeance souhaitee indiquee : " + d.getDateLimite().format(FMT_JOUR), 0.1, 0.14, 0.2);
            }
        }

        if (d.getMotifDecision() != null && !d.getMotifDecision().isBlank()) {
            text(s, "F2", 10, 48, 330, "Observation de l'administration :", 0.078, 0.251, 0.478);
            text(s, "F1", 10, 48, 314, tronquer(d.getMotifDecision(), 90), 0.2, 0.25, 0.32);
        }

        // 5. Bloc Verification Anti-Fraude + QR Code vectoriel reel
        s.append("0.98 0.985 0.995 rg 48 125 499 158 re f\n");
        s.append("0.078 0.251 0.478 RG 1 w 48 125 499 158 re S\n");

        boolean[][] matrix = qr.genererMatrice(verifyUrl);
        double qrSizePts = 122.0;
        double cell = qrSizePts / matrix.length;
        double qrX = 64.0;
        double qrY = 143.0;
        // Fond blanc derriere le QR
        s.append(String.format(java.util.Locale.US, "1 1 1 rg %.2f %.2f %.2f %.2f re f\n",
                qrX - 6, qrY - 6, qrSizePts + 12, qrSizePts + 12));
        s.append("0.06 0.09 0.16 rg\n");
        for (int row = 0; row < matrix.length; row++) {
            for (int col = 0; col < matrix.length; col++) {
                if (matrix[row][col]) {
                    double px = qrX + col * cell;
                    double py = qrY + (matrix.length - 1 - row) * cell;
                    s.append(String.format(java.util.Locale.US, "%.2f %.2f %.2f %.2f re f\n", px, py, cell + 0.15, cell + 0.15));
                }
            }
        }

        text(s, "F2", 12, 208, 254, "VERIFICATION D'AUTHENTICITE (ANTI-FRAUDE)", 0.078, 0.251, 0.478);
        text(s, "F1", 10, 208, 232, "Scannez ce QR Code ou ouvrez l'adresse suivante :", 0.25, 0.30, 0.38);
        text(s, "F2", 9, 208, 214, verifyUrl, 0.078, 0.251, 0.478);
        text(s, "F1", 10, 208, 190, "Code de verification unique :", 0.25, 0.30, 0.38);
        text(s, "F2", 13, 208, 170, code, 0.08, 0.12, 0.20);
        text(s, "F1", 8.5, 208, 146, "Toute alteration du document sera detectee lors du controle en ligne.", 0.40, 0.45, 0.52);

        // 6. Pied de page conformite CDP Senegal
        s.append("0.85 0.88 0.93 RG 0.8 w 48 92 m 547 92 l S\n");
        text(s, "F1", 8.5, 48, 76,
                "Universite Assane Seck de Ziguinchor (UASZ) — Plateforme de dematerialisation des demarches administratives.", 0.40, 0.45, 0.52);
        text(s, "F1", 8.5, 48, 62,
                "Traitement conforme a la Loi n° 2008-12 du 25 janvier 2008 (CDP Senegal). Journal d'audit conserve.", 0.40, 0.45, 0.52);

        return assemblerPdf(s.toString());
    }

    private int champ(StringBuilder s, int y, String label, String valeur) {
        text(s, "F2", 10, 64, y, label, 0.28, 0.33, 0.41);
        text(s, "F1", 10.5, 215, y, tronquer(valeur, 58), 0.06, 0.09, 0.16);
        return y - 22;
    }

    private void text(StringBuilder s, String font, double size, double x, double y, String raw,
                      double r, double g, double b) {
        String clean = normaliserAsciiPdf(raw);
        s.append(String.format(java.util.Locale.US,
                "BT /%s %.1f Tf %.3f %.3f %.3f rg %.1f %.1f Td (%s) Tj ET\n",
                font, size, r, g, b, x, y, escapePdf(clean)));
    }

    private String tronquer(String s, int max) {
        if (s == null) return "-";
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }

    /** Convertit les caracteres accentues UTF-8 vers WinAnsi / ASCII lisible dans les polices standard PDF. */
    private String normaliserAsciiPdf(String input) {
        if (input == null) return "";
        String norm = java.text.Normalizer.normalize(input, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('\u2014', '-')
                .replace('\u2013', '-')
                .replace('\u2019', '\'')
                .replace('\u00AB', '"')
                .replace('\u00BB', '"')
                .replace('\u00B0', 'o');
        StringBuilder out = new StringBuilder();
        for (char c : norm.toCharArray()) {
            if (c >= 32 && c <= 126) out.append(c);
            else out.append(' ');
        }
        return out.toString();
    }

    private String escapePdf(String s) {
        return s.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private byte[] assemblerPdf(String contentStream) {
        byte[] streamBytes = contentStream.getBytes(StandardCharsets.ISO_8859_1);
        List<String> objs = new ArrayList<>();
        objs.add("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");
        objs.add("2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");
        objs.add("3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R /F2 6 0 R >> >> >>\nendobj\n");
        objs.add("4 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n" + contentStream + "endstream\nendobj\n");
        objs.add("5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");
        objs.add("6 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n");

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeAscii(out, "%PDF-1.4\n");
        List<Integer> offsets = new ArrayList<>();
        offsets.add(0);
        for (String obj : objs) {
            offsets.add(out.size());
            writeAscii(out, obj);
        }
        int xrefPos = out.size();
        writeAscii(out, "xref\n0 " + (objs.size() + 1) + "\n");
        writeAscii(out, "0000000000 65535 f \n");
        for (int i = 1; i <= objs.size(); i++) {
            writeAscii(out, String.format("%010d 00000 n \n", offsets.get(i)));
        }
        writeAscii(out, "trailer\n<< /Size " + (objs.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + xrefPos + "\n%%EOF");
        return out.toByteArray();
    }

    private void writeAscii(ByteArrayOutputStream out, String s) {
        byte[] b = s.getBytes(StandardCharsets.ISO_8859_1);
        out.write(b, 0, b.length);
    }
}
