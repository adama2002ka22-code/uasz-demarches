package sn.uasz.demarches.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sn.uasz.demarches.model.ConnaissanceIa;

import java.util.List;

public interface ConnaissanceIaRepository extends JpaRepository<ConnaissanceIa, Long> {
    List<ConnaissanceIa> findAllByOrderByDateCreationDesc();
}
