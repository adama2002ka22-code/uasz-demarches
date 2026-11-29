package sn.uasz.demarches.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Redirige les routes Angular (SPA) vers index.html en mode déploiement tout-en-un
 * afin que les rafraîchissements navigateur et les liens QR code fonctionnent directement.
 */
@Controller
public class SpaForwardController {

    @GetMapping({
            "/accueil",
            "/login",
            "/inscription",
            "/verifier",
            "/verifier/{code}",
            "/guichet",
            "/assistant",
            "/etudiant",
            "/etudiant/dossier/{id}",
            "/agent",
            "/admin"
    })
    public String forwardSpa() {
        return "forward:/index.html";
    }
}
