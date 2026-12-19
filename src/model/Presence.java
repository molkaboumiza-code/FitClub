package model;


import java.time.LocalDateTime;


public class Presence {

    
    private int id;
    
    private int idSeance;
   
    private Adherent adherent;
    
    private boolean present;
    
    private LocalDateTime dateInscription;

    
    public Presence(int id, int idSeance, Adherent adherent, boolean present, LocalDateTime dateInscription) {
        
        this.id = id;
        
        this.idSeance = idSeance;
        
        this.adherent = adherent;
        
        this.present = present;
        
        this.dateInscription = dateInscription;
    }

    
    public int getId() { return id; }
    
    public int getIdSeance() { return idSeance; }
    
    public Adherent getAdherent() { return adherent; }
    
    public boolean isPresent() { return present; }
    
    public void setPresent(boolean present) { this.present = present; }
    
    public LocalDateTime getDateInscription() { return dateInscription; }
}