package ui;

// AWT
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
// Swing
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JWindow;
import javax.swing.Timer;
import util.DatabaseManager;

/**
 * Ecran de démarrage : grande photo, barre de progression, test de la connexion MySQL.
 * JWindow = fenêtre SANS barre de titre (idéal pour un splash screen).
 * Le javax.swing.Timer déclenche actionPerformed toutes les 20 ms pour animer la barre.
 */
public class SplashScreen extends JWindow implements ActionListener {

    // Barre de progression de 0 à 100
    private final JProgressBar progression = new JProgressBar(0, 100);
    // Texte de l'étape en cours
    private final JLabel lblEtape = new JLabel("Démarrage…");
    // Minuterie Swing : appelle this.actionPerformed toutes les 20 ms
    private final Timer minuterie = new Timer(20, this);

    // Constructeur : construit l'écran
    public SplashScreen() {
        // Photo plein cadre avec le nom de l'application
        PanneauImage photo = new PanneauImage("hero", "FitClub", "Gestion de salle de sport", 380, 0);
        // Bas de l'écran : texte + barre
        JPanel bas = new JPanel(new BorderLayout(0, 8));
        // Couleur de fond
        bas.setBackground(Theme.SIDEBAR);
        // Marges intérieures (haut, gauche, bas, droite)
        bas.setBorder(BorderFactory.createEmptyBorder(14, 32, 18, 32));
        // Texte gris clair
        lblEtape.setForeground(new Color(180, 186, 196));
        // Police de lblEtape
        lblEtape.setFont(Theme.PETIT);
        // Barre fine orange sans bordure
        progression.setForeground(Theme.ACCENT);
        // Couleur de fond
        progression.setBackground(Theme.SIDEBAR_SURVOL);
        // Pas de bordure Swing
        progression.setBorderPainted(false);
        // Taille souhaitée de progression
        progression.setPreferredSize(new Dimension(100, 6));
        // Assemblage du bas
        bas.add(lblEtape, BorderLayout.NORTH);
        // Place progression en bas (SOUTH)
        bas.add(progression, BorderLayout.SOUTH);
        // Assemblage général
        JPanel racine = new JPanel(new BorderLayout());
        // Place photo au centre (CENTER)
        racine.add(photo, BorderLayout.CENTER);
        // Place bas en bas (SOUTH)
        racine.add(bas, BorderLayout.SOUTH);
        // Ce panneau devient le contenu de la fenêtre
        setContentPane(racine);
        // Taille et centrage
        setSize(760, 450);
        // Centre la fenêtre sur l'écran
        setLocationRelativeTo(null);
    }

    // Affiche l'écran et lance l'animation
    public void demarrer() {
        // Rend visible
        setVisible(true);
        // Démarre la minuterie
        minuterie.start();
    }

    // Appelée toutes les 20 ms par le Timer
    @Override
    public void actionPerformed(ActionEvent e) {
        // Avance de 1 %
        int valeur = progression.getValue() + 1;
        // Avancement affiché par progression
        progression.setValue(valeur);
        // Etapes selon l'avancement
        if (valeur == 20) {
            // Met à jour le texte de lblEtape
            lblEtape.setText("Lecture de la configuration…");
        } else if (valeur == 40) {
            // Met à jour le texte de lblEtape
            lblEtape.setText("Connexion à la base MySQL…");
            // Test réel de la connexion
            if (!DatabaseManager.testerConnexion()) {
                // Echec : on arrête l'animation et on explique quoi faire
                minuterie.stop();
                // Message d'erreur avec les étapes à suivre
                JOptionPane.showMessageDialog(this,
                        "Impossible de se connecter à MySQL.\n\n"
                                + "1. Démarre MySQL dans le panneau XAMPP\n"
                                + "2. Exécute database/fitclub.sql dans phpMyAdmin\n"
                                + "3. Vérifie config/db.properties et le .jar du pilote\n\n"
                                + "Détails dans logs/fitclub.log",
                        "Connexion impossible", JOptionPane.ERROR_MESSAGE);
                // Ferme proprement
                dispose();
                // Arrête le programme (code 1 = erreur)
                System.exit(1);
            }
        } else if (valeur == 65) {
            // Met à jour le texte de lblEtape
            lblEtape.setText("Chargement de l'interface…");
        } else if (valeur >= 100) {
            // Fin : on arrête la minuterie
            minuterie.stop();
            // Ouvre la fenêtre principale
            new MainFrame().setVisible(true);
            // Ferme le splash
            dispose();
        }
    }
}