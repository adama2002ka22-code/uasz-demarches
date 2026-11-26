package sn.uasz.demarches.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sn.uasz.demarches.model.Role;
import sn.uasz.demarches.model.Utilisateur;

import java.util.List;
import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {
    Optional<Utilisateur> findByEmail(String email);
    Optional<Utilisateur> findByMatricule(String matricule);
    boolean existsByEmail(String email);
    boolean existsByMatricule(String matricule);
    List<Utilisateur> findByRoleInAndActifTrue(List<Role> roles);
    List<Utilisateur> findAllByOrderByRoleAscNomAsc();
}
