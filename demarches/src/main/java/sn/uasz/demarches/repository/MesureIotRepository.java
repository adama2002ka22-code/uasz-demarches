package sn.uasz.demarches.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sn.uasz.demarches.model.MesureIot;

import java.util.Optional;

public interface MesureIotRepository extends JpaRepository<MesureIot, Long> {
    Optional<MesureIot> findTopByOrderByDateMesureDesc();
}
