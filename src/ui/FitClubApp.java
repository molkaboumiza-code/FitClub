package ui;

// Lancement sur le thread graphique de Swing
import javax.swing.SwingUtilities;
import util.Journal;

/**
 * Point d'entrée de l'application : clic droit -> Run As -> Java Application.
 */
public class FitClubApp {

    // Méthode principale
    public static void main(String[] args) {
        // Trace du démarrage dans logs/fitclub.log
        Journal.info("Démarrage de FitClub");
        // invokeLater : Swing doit être manipulé sur son propre thread (l'EDT) ;
        // la lambda () -> {...} est le code exécuté sur ce thread
        SwingUtilities.invokeLater(() -> {
            // Look & Feel et polices
            Theme.appliquerGlobal();
            // Ecran de démarrage, qui ouvrira ensuite MainFrame
            new SplashScreen().demarrer();
        });
    }
}