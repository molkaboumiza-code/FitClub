package ui;

// AWT / IO
import java.awt.Component;
import java.io.File;
import java.io.IOException;
import java.util.List;
// Swing
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;
import util.ConvertisseurLigne;
import util.ExportCSV;
import util.Journal;
import util.PreferencesApp;

/**
 * Côté interface de l'export : JFileChooser pour choisir le fichier, puis appel de util.ExportCSV.
 */
public final class ExportUI {

    // Constructeur privé : classe utilitaire
    private ExportUI() { }

    // Méthode GENERIQUE : demande où enregistrer puis exporte les lignes
    public static <T> void exporter(Component parent, String nomParDefaut, String[] entetes,
                                    List<T> lignes, ConvertisseurLigne<T> convertisseur) {
        // Rien à exporter
        if (lignes.isEmpty()) {
            // Affiche un avertissement à l'utilisateur
            Messages.avertissement(parent, "La liste est vide : rien à exporter.");
            // Sortie immédiate de la méthode
            return;
        }
        // Boîte de dialogue standard « Enregistrer sous » (Chapitre 4 : JFileChooser)
        JFileChooser choix = new JFileChooser();
        // Titre de la boîte
        choix.setDialogTitle("Exporter en CSV");
        // Ouvre dans le dossier du dernier export (préférence sérialisée)
        choix.setCurrentDirectory(new File(PreferencesApp.get().getDossierExport()));
        // Nom de fichier proposé
        choix.setSelectedFile(new File(nomParDefaut));
        // Filtre : seulement les fichiers .csv
        choix.setFileFilter(new FileNameExtensionFilter("Fichier CSV (Excel)", "csv"));
        // L'utilisateur a annulé
        if (choix.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            // Sortie immédiate de la méthode
            return;
        }
        // Fichier choisi, avec l'extension .csv ajoutée si besoin
        File fichier = choix.getSelectedFile();
        // L'utilisateur n'a pas tapé l'extension
        if (!fichier.getName().toLowerCase().endsWith(".csv")) {
            // Même dossier, nom + .csv
            fichier = new File(fichier.getParentFile(), fichier.getName() + ".csv");
        }
        // Le fichier existe déjà : on demande avant d'écraser
        if (fichier.exists() && !Messages.confirmer(parent, "Le fichier " + fichier.getName() + " existe déjà. L'écraser ?")) {
            // Sortie immédiate de la méthode
            return;
        }
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Ecriture
            int nb = ExportCSV.exporter(fichier, entetes, lignes, convertisseur);
            // Mémorise le dossier pour la prochaine fois
            PreferencesApp.get().setDossierExport(fichier.getParent());
            // Confirme l'opération à l'utilisateur
            Messages.info(parent, nb + " ligne(s) exportée(s) dans :\n" + fichier.getAbsolutePath());
        } catch (IOException e) {
            // Disque plein, fichier ouvert dans Excel, droits insuffisants...
            Journal.erreur("Export CSV", e);
            // Affiche un avertissement à l'utilisateur
            Messages.avertissement(parent, "Export impossible : " + e.getMessage()
                    + "\n(le fichier est peut-être ouvert dans Excel)");
        }
    }
}