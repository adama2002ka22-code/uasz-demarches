package sn.uasz.demarches.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sn.uasz.demarches.model.TicketGuichet;

import java.util.List;
import java.util.Optional;

public interface TicketGuichetRepository extends JpaRepository<TicketGuichet, Long> {
    List<TicketGuichet> findByStatutOrderByIdAsc(String statut);
    Optional<TicketGuichet> findFirstByStatutOrderByIdDesc(String statut);
}
