package sn.uasz.demarches.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sn.uasz.demarches.model.Notification;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop30ByDestinataireIdOrderByDateCreationDesc(Long destinataireId);
    long countByDestinataireIdAndLueFalse(Long destinataireId);
}
