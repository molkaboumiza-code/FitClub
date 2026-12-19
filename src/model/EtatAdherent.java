package model;


public enum EtatAdherent {

    
    ACTIF("Actif"),
    SUSPENDU("Suspendu"),
    INACTIF("Inactif");

    
    private final String libelle;

    
    EtatAdherent(String libelle) {
        
        this.libelle = libelle;
    }

    
    public String getLibelle() {
        
        return libelle;
    }
}