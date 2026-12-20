package util;

// Sérialisation d'objets (Chapitre 3 : flux d'objets)
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;

/**
 * Préférences de l'utilisateur, conservées d'une exécution à l'autre :
 * dernière page ouverte, taille de la fenêtre, dossier du dernier export.
 * L'objet entier est SERIALISE dans le fichier fitclub.prefs (ObjectOutputStream)
 * puis relu au démarrage (ObjectInputStream).
 */
public class PreferencesApp implements Serializable {

    // Numéro de version de la classe : si on modifie les attributs, on change ce numéro
    private static final long serialVersionUID = 1L;
    // Fichier de sauvegarde
    private static final String FICHIER = "fitclub.prefs";
    // Instance unique, chargée au premier appel (un attribut static n'est jamais sérialisé)
    private static PreferencesApp instance;

    // Attributs sérialisés (types de base et String : tous sérialisables)
    private String dernierePage = "dashboard";
    // Attribut privé largeur (encapsulation : accessible via getter/setter)
    private int largeur = 1320;
    // Attribut privé hauteur (encapsulation : accessible via getter/setter)
    private int hauteur = 820;
    // Attribut privé maximisee (encapsulation : accessible via getter/setter)
    private boolean maximisee = true;
    // Attribut privé dossierExport (encapsulation : accessible via getter/setter)
    private String dossierExport = System.getProperty("user.home");

    // Constructeur privé : on passe par get()
    private PreferencesApp() { }

    // Renvoie les préférences (lues sur le disque la première fois)
    public static PreferencesApp get() {
        // instance absent (null)
        if (instance == null) {
            // Premier appel : lecture du fichier
            instance = charger();
        }
        // Renvoie l'instance unique
        return instance;
    }

    // Lecture du fichier ; préférences par défaut si absent ou illisible
    private static PreferencesApp charger() {
        // Flux d'objets en lecture sur le fichier (fermé automatiquement)
        try (ObjectInputStream entree = new ObjectInputStream(new FileInputStream(FICHIER))) {
            // readObject renvoie un Object : on le « caste » vers son vrai type
            return (PreferencesApp) entree.readObject();
        } catch (IOException | ClassNotFoundException e) {
            // Premier lancement (fichier absent) ou ancienne version : valeurs par défaut
            return new PreferencesApp();
        }
    }

    // Ecriture de l'objet entier dans le fichier
    public void sauvegarder() {
        // Flux d'objets en écriture sur le fichier (fermé automatiquement)
        try (ObjectOutputStream sortie = new ObjectOutputStream(new FileOutputStream(FICHIER))) {
            // writeObject transforme l'objet en suite d'octets
            sortie.writeObject(this);
        } catch (IOException e) {
            // Ecrit l'erreur dans logs/fitclub.log
            Journal.erreur("Sauvegarde des préférences impossible", e);
        }
    }

    // Getters / setters
    public String getDernierePage() { return dernierePage; }
    // Setter : modifie dernierePage
    public void setDernierePage(String dernierePage) { this.dernierePage = dernierePage; }
    // Getter : renvoie largeur
    public int getLargeur() { return largeur; }
    // Getter : renvoie hauteur
    public int getHauteur() { return hauteur; }
    // Getter : renvoie maximisee
    public boolean isMaximisee() { return maximisee; }
    // Getter : renvoie dossierExport
    public String getDossierExport() { return dossierExport; }
    // Setter : modifie dossierExport
    public void setDossierExport(String dossierExport) { this.dossierExport = dossierExport; }

    // Mémorise la taille et l'état de la fenêtre
    public void setFenetre(int largeur, int hauteur, boolean maximisee) {
        // Mémorise largeur dans l'attribut largeur
        this.largeur = largeur;
        // Mémorise hauteur dans l'attribut hauteur
        this.hauteur = hauteur;
        // Mémorise maximisee dans l'attribut maximisee
        this.maximisee = maximisee;
    }
}