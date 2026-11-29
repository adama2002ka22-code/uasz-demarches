package sn.uasz.demarches;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestExecutionListeners(DependencyInjectionTestExecutionListener.class)
class DemarchesIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void parcoursCompletConnexionDirecteImportCsvQrPdfEtAdmin() throws Exception {
        // 1. Inscription publique desactivee (403)
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Intrus\",\"email\":\"intrus@test.sn\",\"motDePasse\":\"12345678\"}"))
                .andExpect(status().isForbidden());

        // 2. Catalogue public charge les 7 demarches UASZ
        mvc.perform(get("/api/catalogue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7));

        // 3. Verification publique anti-fraude + matricule + QR SVG
        mvc.perform(get("/api/public/verifier/UASZ-2026-0001-VALIDE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authentique").value(true))
                .andExpect(jsonPath("$.valide").value(true))
                .andExpect(jsonPath("$.matricule").value("202201746"))
                .andExpect(jsonPath("$.qrSvg").isNotEmpty());

        // 4. Connexion directe etudiant avec email + numero de carte etudiant (matricule)
        String tokenEtudiant = connecter("etudiant@uasz.sn", "202201746");
        MvcResult pdfRes = mvc.perform(get("/api/dossiers/1/document-pdf")
                        .header("Authorization", "Bearer " + tokenEtudiant))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertThat(new String(pdfBytes, 0, 5)).isEqualTo("%PDF-");
        assertThat(pdfBytes.length).isGreaterThan(1000);

        // 5. Connexion admin + import CSV d'etudiants + stats + export CSV
        String tokenAdmin = connecter("admin@uasz.sn", "Admin1234!");
        String csv = "matricule;nom;email;ufr;filiere;niveau\n" +
                "202300999;Hawa Diallo;hawa.diallo@uasz.sn;UFR ST;L2I;Licence 3\n";
        MockMultipartFile file = new MockMultipartFile(
                "fichier", "etudiants.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));
        mvc.perform(multipart("/api/admin/etudiants/import-csv")
                        .file(file)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.importes").value(1));

        // L'etudiante importee peut se connecter immediatement avec email + numero de carte !
        String tokenHawa = connecter("hawa.diallo@uasz.sn", "202300999");
        assertThat(tokenHawa).isNotBlank();

        mvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDossiers").value(18));

        // 6. Phase 2 : IA Orientation ML + Chatbot + Metriques + IoT Guichet
        mvc.perform(post("/api/ia/orienter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texte\":\"Je veux faire signer ma convention de stage en entreprise\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categorie").value("CONVENTION_STAGE"));

        mvc.perform(post("/api/ia/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Quelles pièces pour une demande de bourse ?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suggestionDemarche").value("BOURSE"));

        mvc.perform(post("/api/ia/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Comment valider mon semestre et mes crédits UE ?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serviceCompetent").value("Pédagogie & Examens (LMD)"));

        mvc.perform(post("/api/ia/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Est-ce que tu sais lire ?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.relaisHumain").value(false));

        mvc.perform(get("/assistant"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/ia/metriques"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataset_lignes").value(420));

        // 6b. Manquements ajoutes : tolerance SMS char_wb, estimation delai, anomalies & pilotage IA
        mvc.perform(post("/api/ia/orienter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texte\":\"bjr jai bsoin dune atestasion de reussite\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categorie").value("ATTESTATION"));

        mvc.perform(get("/api/ia/estimer-delai").param("typeDemande", "BOURSE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.delaiEstimeJours").isNumber())
                .andExpect(jsonPath("$.niveauCharge").isNotEmpty());

        mvc.perform(get("/api/ia/pilotage")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previsionCharge.dossiersOuverts").isNumber())
                .andExpect(jsonPath("$.equiteParUfr").isArray())
                .andExpect(jsonPath("$.anomaliesActives").isNotEmpty())
                .andExpect(jsonPath("$.journalAudit").isNotEmpty());

        mvc.perform(get("/api/dossiers/2")
                        .header("Authorization", "Bearer " + tokenEtudiant))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.delaiEstimeJours").isNumber());

        mvc.perform(get("/api/iot/etat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.simule").value(true));

        mvc.perform(post("/api/iot/tickets")
                        .header("Authorization", "Bearer " + tokenEtudiant)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"service\":\"Scolarité Centrale\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numero").value("A-001"));
    }

    private String connecter(String email, String mdp) throws Exception {
        String body = "{\"email\":\"" + email + "\",\"motDePasse\":\"" + mdp + "\"}";
        String resp = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        int i = resp.indexOf("\"token\":\"") + 9;
        int j = resp.indexOf("\"", i);
        return resp.substring(i, j);
    }
}
