package ui;

// AWT
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.SQLException;
// Collections
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
// Swing
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import dao.StatsDAO;

/**
 * Page « Statistiques » : 6 graphiques (fréquentation par activité et par coach, taux de remplissage,
 * recettes par type d'abonnement, adhérents les plus actifs, activités les plus suivies),
 * filtrés par période, et export CSV de tous les chiffres.
 */
public class StatsPanel extends JPanel implements Rafraichissable {

    // Libellés des périodes et nombre de jours correspondant (même indice dans les deux tableaux)
    private static final String[] PERIODES = {"30 derniers jours", "7 derniers jours", "90 derniers jours", "Tout l'historique"};
    // Nombre de jours correspondant à chaque période (même indice que PERIODES)
    private static final int[] JOURS = {30, 7, 90, StatsDAO.TOUT};

    // DAO
    private final StatsDAO dao = new StatsDAO();
    // Choix de la période
    private final JComboBox<String> cmbPeriode = new JComboBox<>(PERIODES);
    // Les 6 graphiques
    private final GraphiqueBarres gFrequentation = new GraphiqueBarres(" prés.", Theme.ACCENT);
    // Composant gRemplissage (GraphiqueBarres)
    private final GraphiqueBarres gRemplissage = new GraphiqueBarres(" %", Theme.INFO);
    // Composant gRecettes (GraphiqueBarres)
    private final GraphiqueBarres gRecettes = new GraphiqueBarres(" DT", Theme.SUCCES);
    // Composant gCoachs (GraphiqueBarres)
    private final GraphiqueBarres gCoachs = new GraphiqueBarres(" prés.", new Color(124, 58, 237));
    // Composant gAdherents (GraphiqueBarres)
    private final GraphiqueBarres gAdherents = new GraphiqueBarres(" prés.", Theme.ALERTE);
    // Composant gSuivies (GraphiqueBarres)
    private final GraphiqueBarres gSuivies = new GraphiqueBarres(" inscr.", new Color(219, 39, 119));

    // Constructeur
    public StatsPanel() {
        // Constructeur de la classe mère : panneau en BorderLayout
        super(new BorderLayout());
        // Transparent : on voit le fond de ce qui est derrière
        setOpaque(false);
        // Bouton d'export
        BoutonStyle btnExporter = new BoutonStyle("Exporter CSV", "exporter", BoutonStyle.Variante.SECONDAIRE);
        // Lambda : au clic / changement de btnExporter, exécute exporter()
        btnExporter.addActionListener(e -> exporter());
        // Libellé + liste de la période
        JLabel lblPeriode = new JLabel("Période :");
        // Couleur du texte de lblPeriode
        lblPeriode.setForeground(Theme.TEXTE_SECONDAIRE);
        // Applique le style de la charte à cmbPeriode
        Theme.styliserCombo(cmbPeriode);
        // Lambda : au clic / changement de cmbPeriode, exécute rafraichir()
        cmbPeriode.addActionListener(e -> rafraichir());
        // En-tête de page (titre, sous-titre, boutons) placé en haut
        add(Theme.creerEntete("Statistiques", "Fréquentation, remplissage, recettes et adhérents les plus actifs.",
                lblPeriode, cmbPeriode, btnExporter), BorderLayout.NORTH);
        // Grille 2 lignes x 3 colonnes de cartes
        JPanel grille = new JPanel(new GridLayout(2, 3, 18, 18));
        // Transparent : on voit le fond de ce qui est derrière
        grille.setOpaque(false);
        // Carte « Fréquentation par activité »
        grille.add(carte("Fréquentation par activité", gFrequentation));
        // Carte « Taux de remplissage des séances »
        grille.add(carte("Taux de remplissage des séances", gRemplissage));
        // Carte « Recettes par type d'abonnement »
        grille.add(carte("Recettes par type d'abonnement", gRecettes));
        // Carte « Fréquentation par coach »
        grille.add(carte("Fréquentation par coach", gCoachs));
        // Carte « Adhérents les plus actifs »
        grille.add(carte("Adhérents les plus actifs", gAdherents));
        // Carte « Activités les plus suivies »
        grille.add(carte("Activités les plus suivies", gSuivies));
        // Place grille au centre (CENTER)
        add(grille, BorderLayout.CENTER);
    }

    // Nombre de jours de la période choisie
    private int jours() {
        // Même indice que le libellé choisi
        return JOURS[cmbPeriode.getSelectedIndex()];
    }

    // Recharge tous les graphiques
    @Override
    public void rafraichir() {
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Nombre de jours de la période
            int j = jours();
            // Charge les données du graphique gFrequentation
            gFrequentation.setDonnees(dao.frequentationParActivite(j));
            // Charge les données du graphique gRemplissage
            gRemplissage.setDonnees(dao.tauxRemplissageParActivite(j));
            // Charge les données du graphique gRecettes
            gRecettes.setDonnees(dao.recettesParType(j));
            // Charge les données du graphique gCoachs
            gCoachs.setDonnees(dao.frequentationParCoach(j));
            // Charge les données du graphique gAdherents
            gAdherents.setDonnees(dao.adherentsLesPlusActifs(j, 6));
            // Charge les données du graphique gSuivies
            gSuivies.setDonnees(dao.activitesLesPlusSuivies(j, 6));
        } catch (SQLException e) {
            // Affiche l'erreur de base de données et l'écrit dans le journal
            Messages.erreurSQL(this, e);
        }
    }

    // Exporte tous les chiffres dans un seul CSV : Indicateur ; Libellé ; Valeur
    private void exporter() {
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Nombre de jours de la période
            int j = jours();
            // Une ligne CSV = un tableau de 3 chaînes
            List<String[]> lignes = new ArrayList<>();
            // Ajoute les lignes « Fréquentation par activité » au CSV
            ajouter(lignes, "Fréquentation par activité", dao.frequentationParActivite(j));
            // Ajoute les lignes « Taux de remplissage (%) » au CSV
            ajouter(lignes, "Taux de remplissage (%)", dao.tauxRemplissageParActivite(j));
            // Ajoute les lignes « Recettes par type (DT) » au CSV
            ajouter(lignes, "Recettes par type (DT)", dao.recettesParType(j));
            // Ajoute les lignes « Fréquentation par coach » au CSV
            ajouter(lignes, "Fréquentation par coach", dao.frequentationParCoach(j));
            // Ajoute les lignes « Adhérents les plus actifs » au CSV
            ajouter(lignes, "Adhérents les plus actifs", dao.adherentsLesPlusActifs(j, 50));
            // Les lignes sont déjà des tableaux : le convertisseur les renvoie telles quelles
            ExportUI.exporter(this, "fitclub-statistiques.csv", new String[]{"Indicateur", "Libellé", "Valeur"},
                    lignes, ligne -> ligne);
        } catch (SQLException e) {
            // Affiche l'erreur de base de données et l'écrit dans le journal
            Messages.erreurSQL(this, e);
        }
    }

    // Ajoute chaque couple (libellé, valeur) de la Map comme une ligne CSV
    private static void ajouter(List<String[]> lignes, String indicateur, Map<String, ? extends Number> donnees) {
        // Parcourt chaque couple (libellé, valeur)
        for (Map.Entry<String, ? extends Number> e : donnees.entrySet()) {
            // Une ligne CSV de 3 cases
            lignes.add(new String[]{indicateur, e.getKey(), String.valueOf(e.getValue())});
        }
    }

    // Carte avec titre + graphique
    private static CartePanel carte(String titre, GraphiqueBarres graphique) {
        // Carte blanche carte en BorderLayout
        CartePanel carte = new CartePanel(new BorderLayout(0, 12));
        // Libellé
        JLabel lbl = new JLabel(titre);
        // Police de lbl
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 15));
        // Couleur du texte de lbl
        lbl.setForeground(Theme.TEXTE);
        // Place lbl en haut (NORTH)
        carte.add(lbl, BorderLayout.NORTH);
        // Place graphique au centre (CENTER)
        carte.add(graphique, BorderLayout.CENTER);
        // Renvoie le composant construit
        return carte;
    }
}