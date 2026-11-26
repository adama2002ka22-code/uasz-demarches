package sn.uasz.demarches.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

/** Enregistre les pieces jointes sur le disque, dans le dossier "uploads/<idDossier>/". */
@Service
public class StockageService {

    private static final Set<String> EXTENSIONS = Set.of("pdf", "jpg", "jpeg", "png");

    private final Path racine;

    public StockageService(@Value("${app.upload-dir}") String dossierRacine) throws IOException {
        this.racine = Path.of(dossierRacine).toAbsolutePath().normalize();
        Files.createDirectories(this.racine);
    }

    /** Retourne le nom sous lequel le fichier a ete enregistre. */
    public String enregistrer(Long dossierId, MultipartFile fichier) {
        if (fichier == null || fichier.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fichier vide");
        }
        String original = fichier.getOriginalFilename() == null ? "fichier" : fichier.getOriginalFilename();
        original = Path.of(original).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");

        String extension = original.contains(".")
                ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!EXTENSIONS.contains(extension)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Format non accepte (pdf, jpg, jpeg ou png seulement)");
        }

        String nomStocke = UUID.randomUUID() + "_" + original;
        try {
            Path dossier = racine.resolve(String.valueOf(dossierId));
            Files.createDirectories(dossier);
            try (InputStream in = fichier.getInputStream()) {
                Files.copy(in, dossier.resolve(nomStocke), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Echec de l'enregistrement du fichier");
        }
        return nomStocke;
    }

    public Resource charger(Long dossierId, String nomStocke) {
        try {
            Path chemin = racine.resolve(String.valueOf(dossierId)).resolve(nomStocke).normalize();
            if (!chemin.startsWith(racine) || !Files.exists(chemin)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fichier introuvable");
            }
            return new UrlResource(chemin.toUri());
        } catch (MalformedURLException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fichier introuvable");
        }
    }
}