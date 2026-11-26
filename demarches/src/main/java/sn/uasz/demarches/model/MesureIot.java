package sn.uasz.demarches.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Mesure IoT (capteur physique ou simulateur clairement identifie par simule=true). */
@Entity
public class MesureIot {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String capteur = "SIMULATEUR-UASZ-01";

    private boolean simule = true;

    private int personnesEnAttente;

    private int guichetsOuverts = 2;

    private double temperatureArchives;

    private double humiditeArchives;

    private LocalDateTime dateMesure = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCapteur() { return capteur; }
    public void setCapteur(String capteur) { this.capteur = capteur; }

    public boolean isSimule() { return simule; }
    public void setSimule(boolean simule) { this.simule = simule; }

    public int getPersonnesEnAttente() { return personnesEnAttente; }
    public void setPersonnesEnAttente(int personnesEnAttente) { this.personnesEnAttente = personnesEnAttente; }

    public int getGuichetsOuverts() { return guichetsOuverts; }
    public void setGuichetsOuverts(int guichetsOuverts) { this.guichetsOuverts = guichetsOuverts; }

    public double getTemperatureArchives() { return temperatureArchives; }
    public void setTemperatureArchives(double temperatureArchives) { this.temperatureArchives = temperatureArchives; }

    public double getHumiditeArchives() { return humiditeArchives; }
    public void setHumiditeArchives(double humiditeArchives) { this.humiditeArchives = humiditeArchives; }

    public LocalDateTime getDateMesure() { return dateMesure; }
    public void setDateMesure(LocalDateTime dateMesure) { this.dateMesure = dateMesure; }
}
