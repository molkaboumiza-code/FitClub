package model;


public class Activite {

    
    private int id;
    
    private String nom;
    
    private String type;

    private int dureeMinutes;
    
    private int capacite;
    
    private double tarif;
   
    private String image;
    
    private Coach coach;



    public Activite() {
        
        this.image = "defaut";
    }

    
    public Activite(int id, String nom, String type, int dureeMinutes, int capacite,
                    double tarif, String image, Coach coach) {
        
        this.id = id;
        
        this.nom = nom;
        
        this.type = type;
        
        this.dureeMinutes = dureeMinutes;
        
        this.capacite = capacite;
        
        this.tarif = tarif;
        
        this.image = image;
        
        this.coach = coach;
    }

    
    public String getNomCoach() {
        
        return (coach == null) ? "Aucun coach" : coach.getNomComplet();
    }

    
    public int getId() { return id; }
    
    public void setId(int id) { this.id = id; }
    
    public String getNom() { return nom; }
    
    public void setNom(String nom) { this.nom = nom; }
    
    public String getType() { return type; }
    
    public void setType(String type) { this.type = type; }
    
    public int getDureeMinutes() { return dureeMinutes; }
    
    public void setDureeMinutes(int dureeMinutes) { this.dureeMinutes = dureeMinutes; }
    
    public int getCapacite() { return capacite; }
    
    public void setCapacite(int capacite) { this.capacite = capacite; }
    
    public double getTarif() { return tarif; }
    
    public void setTarif(double tarif) { this.tarif = tarif; }
    
    public String getImage() { return image; }
    
    public void setImage(String image) { this.image = image; }
    
    public Coach getCoach() { return coach; }
    
    public void setCoach(Coach coach) { this.coach = coach; }

    
    @Override
    public String toString() {
        
        return nom;
    }
}