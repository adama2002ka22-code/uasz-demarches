package sn.uasz.demarches.service;

import org.springframework.stereotype.Service;
import sn.uasz.demarches.model.Notification;
import sn.uasz.demarches.model.Role;
import sn.uasz.demarches.model.Utilisateur;
import sn.uasz.demarches.repository.NotificationRepository;
import sn.uasz.demarches.repository.UtilisateurRepository;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notifRepo;
    private final UtilisateurRepository utilisateurRepo;

    public NotificationService(NotificationRepository notifRepo, UtilisateurRepository utilisateurRepo) {
        this.notifRepo = notifRepo;
        this.utilisateurRepo = utilisateurRepo;
    }

    public void notifier(Utilisateur destinataire, Long dossierId, String titre, String message) {
        Notification n = new Notification();
        n.setDestinataire(destinataire);
        n.setDossierId(dossierId);
        n.setTitre(titre);
        n.setMessage(message);
        notifRepo.save(n);
    }

    public void notifierAgents(Long dossierId, String serviceCompetent, String titre, String message) {
        List<Utilisateur> agents = utilisateurRepo.findByRoleInAndActifTrue(List.of(Role.AGENT, Role.ADMIN));
        for (Utilisateur a : agents) {
            boolean concerne = a.getRole() == Role.ADMIN
                    || a.getServiceAffecte() == null
                    || a.getServiceAffecte().isBlank()
                    || serviceCompetent == null
                    || a.getServiceAffecte().equalsIgnoreCase(serviceCompetent);
            if (concerne) {
                notifier(a, dossierId, titre, message);
            }
        }
    }
}
