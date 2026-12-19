package model;


import java.time.LocalDate;
import java.time.temporal.ChronoUnit;


public class Abonnement {

    
    public static final int SEUIL_ALERTE_JOURS = 7;

    
    private int id;
    
    private Adherent adherent;
    
    private TypeAbonnement type;
    
    private LocalDate dateDebut;
   
    private LocalDate dateFin;
    
    private double tarif;
    
    private StatutAbonnement statut;

    
    public Abonnement() {
       
        this.statut = StatutAbonnement.ACTIF;
    }

    
    public Abonnement(int id, Adherent adherent, TypeAbonnement type, LocalDate dateDebut,
                      LocalDate dateFin, double tarif, StatutAbonnement statut) {
        
        this.id = id;
        
        this.adherent = adherent;


        this.type = type;
        
        this.dateDebut = dateDebut;
        
        this.dateFin = dateFin;
        
        this.tarif = tarif;
        
        this.statut = statut;
    }

    
    public boolean couvre(LocalDate jour) {
        
        return statut == StatutAbonnement.ACTIF
                && !jour.isBefore(dateDebut)
                && !jour.isAfter(dateFin);
    }

    
    public long joursRestants() {


        return ChronoUnit.DAYS.between(LocalDate.now(), dateFin);
    }



    public String getEtatAffichage() {
       
        if (statut == StatutAbonnement.RESILIE) {
            
            return "Résilié";
        }
        
        LocalDate aujourdhui = LocalDate.now();
        
        if (dateFin.isBefore(aujourdhui)) {
            
            return "Expiré";
        }
        
        if (dateDebut.isAfter(aujourdhui)) {
            
            return "À venir";
        }
        
        if (joursRestants() <= SEUIL_ALERTE_JOURS) {
            
            return "Expire bientôt";
        }
        
        return "Actif";
    }

    
    public int getId() { return id; }
    
    public void setId(int id) { this.id = id; }
    
    public Adherent getAdherent() { return adherent; }
    
    public void setAdherent(Adherent adherent) { this.adherent = adherent; }
    
    public TypeAbonnement getType() { return type; }
    
    public void setType(TypeAbonnement type) { this.type = type; }
    
    public LocalDate getDateDebut() { return dateDebut; }
    
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }
    
    public LocalDate getDateFin() { return dateFin; }
    
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }
    
    public double getTarif() { return tarif; }
    
    public void setTarif(double tarif) { this.tarif = tarif; }
    
    public StatutAbonnement getStatut() { return statut; }
    
    public void setStatut(StatutAbonnement statut) { this.statut = statut; }
}