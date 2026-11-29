package sn.uasz.demarches.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sn.uasz.demarches.model.AuditIa;

import java.util.List;

public interface AuditIaRepository extends JpaRepository<AuditIa, Long> {
    List<AuditIa> findTop20ByOrderByHorodatageDesc();
}
