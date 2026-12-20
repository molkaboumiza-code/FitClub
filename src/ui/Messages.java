package ui;

// Composant parent des boîtes de dialogue
import java.awt.Component;
import java.sql.SQLException;
import javax.swing.JOptionPane;
import util.Journal;

/**
 * Raccourcis pour les boîtes de dialogue JOptionPane (Chapitre 4),
 * afin d'avoir partout les mêmes titres et les mêmes icônes.
 */
public final class Messages {

    // Constructeur privé : classe utilitaire
    private Messages() { }

    // Message d'information (icône « i »)
    public static void info(Component parent, String message) {
        // showMessageDialog : simple message avec un bouton OK
        JOptionPane.showMessageDialog(parent, message, "FitClub", JOptionPane.INFORMATION_MESSAGE);
    }

    // Avertissement (règle métier non respectée, saisie invalide...)
    public static void avertissement(Component parent, String message) {
        // Icône triangle jaune
        JOptionPane.showMessageDialog(parent, message, "Attention", JOptionPane.WARNING_MESSAGE);
    }

    // Erreur SQL : on l'écrit dans le journal ET on l'affiche
    public static void erreurSQL(Component parent, SQLException e) {
        // Trace dans logs/fitclub.log
        Journal.erreur("Erreur SQL", e);
        // Message pour l'utilisateur
        JOptionPane.showMessageDialog(parent,
                "Erreur d'accès à la base de données :\n" + e.getMessage()
                        + "\n\nVérifie que MySQL est démarré dans XAMPP.",
                "Erreur base de données", JOptionPane.ERROR_MESSAGE);
    }

    // Question Oui / Non ; renvoie true si l'utilisateur répond Oui
    public static boolean confirmer(Component parent, String question) {
        // showConfirmDialog renvoie le bouton cliqué sous forme d'entier
        int choix = JOptionPane.showConfirmDialog(parent, question, "Confirmation",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        // On compare avec la constante YES_OPTION
        return choix == JOptionPane.YES_OPTION;
    }
}