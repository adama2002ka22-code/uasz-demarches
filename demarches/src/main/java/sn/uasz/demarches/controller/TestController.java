package sn.uasz.demarches.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Routes de test pour verifier les roles. A supprimer quand les vraies routes existeront. */
@RestController
public class TestController {

    @GetMapping("/api/me")
    public Map<String, Object> me(Authentication auth) {
        return Map.of("email", auth.getName(), "roles", auth.getAuthorities().toString());
    }

    @GetMapping("/api/agent/ping")
    public Map<String, String> agentPing() {
        return Map.of("message", "Acces agent OK");
    }

    @GetMapping("/api/admin/ping")
    public Map<String, String> adminPing() {
        return Map.of("message", "Acces admin OK");
    }
}
