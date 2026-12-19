package model;


import java.time.LocalDate;


public class TypeAbonnement {

    
    private int id;
    
    private String libelle;
    
    private int dureeMois;
    
    private double tarif;

    
    public TypeAbonnement(int id, String libelle, int dureeMois, double tarif) {
        
        this.id = id;
        
        this.libelle = libelle;
        
        this.dureeMois = dureeMois;
        
        this.tarif = tarif;
    }

    
    public LocalDate calculerDateFin(LocalDate dateDebut) {
        
        return dateDebut.plusMonths(dureeMois).minusDays(1);
    }

    
    public int getId() { return id; }
    
    public String getLibelle() { return libelle; }
    
    public int getDureeMois() { return dureeMois; }
    
    public double getTarif() { return tarif; }

    
    @Override
    public String toString() {
        
        return libelle + " – " + String.format("%.2f DT", tarif);
    }
}