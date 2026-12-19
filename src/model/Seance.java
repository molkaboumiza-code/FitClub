package model;


import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;


public class Seance {

    
    private static final DateTimeFormatter FORMAT_HEURE = DateTimeFormatter.ofPattern("HH:mm");

    
    private int id;
    
    private Activite activite;
    
    private Coach coach;
    
    private LocalDate date;
    
    private LocalTime heure;
    
    private String salle;
   
    private int nbInscrits;
    
    private int nbPresents;

    
    public Seance() { }

    
    public Seance(int id, Activite activite, Coach coach, LocalDate date, LocalTime heure, String salle) {
        
        this.id = id;
        
        this.activite = activite;
        
        this.coach = coach;
        
        this.date = date;
        
        this.heure = heure;
        
        this.salle = salle;
    }

    
    public int placesRestantes() {
        
        return Math.max(0, activite.getCapacite() - nbInscrits);
    }

    
    public boolean estComplete() {
        
        return placesRestantes() == 0;
    }

    
    public int tauxRemplissage() {
        
        return (int) Math.round(100.0 * nbInscrits / activite.getCapacite());
    }

    
    public LocalTime getHeureFin() {
        
        return heure.plusMinutes(activite.getDureeMinutes());
    }

    
    public String getCreneau() {
        
        return heure.format(FORMAT_HEURE) + " – " + getHeureFin().format(FORMAT_HEURE);
    }

    
    public int getId() { return id; }
   
    public void setId(int id) { this.id = id; }
    
    public Activite getActivite() { return activite; }
    
    public void setActivite(Activite activite) { this.activite = activite; }
    
    public Coach getCoach() { return coach; }
    
    public void setCoach(Coach coach) { this.coach = coach; }
    
    public LocalDate getDate() { return date; }
    
    public void setDate(LocalDate date) { this.date = date; }


    public LocalTime getHeure() { return heure; }
    
    public void setHeure(LocalTime heure) { this.heure = heure; }
    
    public String getSalle() { return salle; }
    
    public void setSalle(String salle) { this.salle = salle; }
   
    public int getNbInscrits() { return nbInscrits; }
    
    public void setNbInscrits(int nbInscrits) { this.nbInscrits = nbInscrits; }
    
    public int getNbPresents() { return nbPresents; }
    
    public void setNbPresents(int nbPresents) { this.nbPresents = nbPresents; }

    
    @Override
    public String toString() {
        
        return activite.getNom() + " – " + getCreneau();
    }
}