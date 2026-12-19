package model;


import java.time.LocalDate;


public class Adherent extends Personne {

    
    private String numero;
    
    private String email;
    
    private EtatAdherent etat;
    
    private LocalDate dateInscription;

    
    public Adherent() {
        
        super();
        
        this.etat = EtatAdherent.ACTIF;
        
        this.dateInscription = LocalDate.now();
    }

   
    public Adherent(int id, String numero, String nom, String prenom, String telephone,
                    String email, EtatAdherent etat, LocalDate dateInscription) {
        
        super(id, nom, prenom, telephone);
        
        this.numero = numero;
        
        this.email = email;
        
        this.etat = etat;
        
        this.dateInscription = dateInscription;
    }

   
    public String getRole() {
        
        return "Adhérent";
    }

    
    public boolean estActif() {
       
        return etat == EtatAdherent.ACTIF;
    }



    public String getNumero() { return numero; }
    
    public void setNumero(String numero) { this.numero = numero; }
   
    public String getEmail() { return email; }
    
    public void setEmail(String email) { this.email = email; }
    
    public EtatAdherent getEtat() { return etat; }
    
    public void setEtat(EtatAdherent etat) { this.etat = etat; }
    
    public LocalDate getDateInscription() { return dateInscription; }
    
    public void setDateInscription(LocalDate dateInscription) { this.dateInscription = dateInscription; }



    @Override
    public String toString() {


        return numero + " – " + super.toString();
    }
}