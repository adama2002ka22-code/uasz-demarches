package sn.uasz.demarches.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sn.uasz.demarches.model.Procedure;

import java.util.List;
import java.util.Optional;

public interface ProcedureRepository extends JpaRepository<Procedure, Long> {
    Optional<Procedure> findByCode(String code);
    boolean existsByCode(String code);
    List<Procedure> findByActiveTrueOrderByLibelleAsc();
    List<Procedure> findAllByOrderByLibelleAsc();
}
