package sn.uasz.demarches.dto;

import sn.uasz.demarches.model.Notification;

import java.time.LocalDateTime;

public record NotificationDto(
        Long id,
        Long dossierId,
        String titre,
        String message,
        boolean lue,
        LocalDateTime dateCreation
) {
    public static NotificationDto depuis(Notification n) {
        return new NotificationDto(
                n.getId(),
                n.getDossierId(),
                n.getTitre(),
                n.getMessage(),
                n.isLue(),
                n.getDateCreation()
        );
    }
}
