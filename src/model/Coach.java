package model;


public class Coach extends Personne {

    
    private String matricule;
    
    private String specialite;

    
    public Coach() {
        
        super();
    }



    public Coach(int id, String matricule, String nom, String prenom, String specialite, String telephone) {
        
        super(id, nom, prenom, telephone);
        
        this.matricule = matricule;
        
        this.specialite = specialite;
    }

    
    @Override
    public String getRole() {
        
        return "Coach";
    }

    
    public String getMatricule() { return matricule; }
    
    public void setMatricule(String matricule) { this.matricule = matricule; }
    
    public String getSpecialite() { return specialite; }
    
    public void setSpecialite(String specialite) { this.specialite = specialite; }

   
    @Override
    public String toString() {
        
        return getNomComplet() + " (" + specialite + ")";
    }
}