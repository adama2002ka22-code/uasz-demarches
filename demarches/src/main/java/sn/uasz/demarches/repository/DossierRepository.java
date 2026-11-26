package sn.uasz.demarches.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sn.uasz.demarches.model.Dossier;
import sn.uasz.demarches.model.StatutDossier;

import java.util.List;
import java.util.Optional;

public interface DossierRepository extends JpaRepository<Dossier, Long> {
    List<Dossier> findByEtudiantIdOrderByDateDepotDesc(Long etudiantId);
    List<Dossier> findByStatutOrderByDateLimiteAsc(StatutDossier statut);
    List<Dossier> findAllByOrderByDateDepotDesc();
    Optional<Dossier> findByCodeVerification(String codeVerification);
}
