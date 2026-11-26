package sn.uasz.demarches.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import sn.uasz.demarches.dto.NotificationDto;
import sn.uasz.demarches.model.Notification;
import sn.uasz.demarches.model.Utilisateur;
import sn.uasz.demarches.repository.NotificationRepository;
import sn.uasz.demarches.service.DossierService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationRepository notifRepo;
    private final DossierService dossierService;

    public NotificationController(NotificationRepository notifRepo, DossierService dossierService) {
        this.notifRepo = notifRepo;
        this.dossierService = dossierService;
    }

    @GetMapping
    public Map<String, Object> mesNotifications(Authentication auth) {
        Utilisateur u = dossierService.utilisateur(auth.getName());
        List<NotificationDto> items = notifRepo.findTop30ByDestinataireIdOrderByDateCreationDesc(u.getId())
                .stream().map(NotificationDto::depuis).toList();
        long nonLues = notifRepo.countByDestinataireIdAndLueFalse(u.getId());
        return Map.of("nonLues", nonLues, "items", items);
    }

    @PostMapping("/{id}/lire")
    public NotificationDto marquerLue(@PathVariable Long id, Authentication auth) {
        Utilisateur u = dossierService.utilisateur(auth.getName());
        Notification n = notifRepo.findById(id)
                .filter(notif -> notif.getDestinataire().getId().equals(u.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification introuvable"));
        n.setLue(true);
        return NotificationDto.depuis(notifRepo.save(n));
    }

    @PostMapping("/tout-lire")
    public Map<String, Object> toutMarquerLu(Authentication auth) {
        Utilisateur u = dossierService.utilisateur(auth.getName());
        List<Notification> liste = notifRepo.findTop30ByDestinataireIdOrderByDateCreationDesc(u.getId());
        for (Notification n : liste) {
            if (!n.isLue()) {
                n.setLue(true);
                notifRepo.save(n);
            }
        }
        return Map.of("ok", true);
    }
}
