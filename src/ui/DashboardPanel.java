package ui;

// AWT
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
// Swing
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import dao.AbonnementDAO;
import dao.SeanceDAO;
import dao.StatsDAO;
import model.Abonnement;
import model.Seance;
import util.Validateur;

/**
 * Tableau de bord : bannière photo, 4 indicateurs clés (KPI), séances du jour,
 * abonnements qui expirent bientôt et activités les plus suivies.
 */
public class DashboardPanel extends JPanel implements Rafraichissable {

    // DAO
    private final StatsDAO statsDAO = new StatsDAO();
    // Accès aux données : SeanceDAO
    private final SeanceDAO seanceDAO = new SeanceDAO();
    // Accès aux données : AbonnementDAO
    private final AbonnementDAO abonnementDAO = new AbonnementDAO();

    // Bannière (son sous-titre change selon les données)
    private final PanneauImage banniere = new PanneauImage("banniere", "Bienvenue sur FitClub", "", 170, 18);
    // Les 4 cartes KPI
    private final CarteKPI kpiActifs = new CarteKPI("Adhérents actifs", "adherents", Theme.ACCENT);
    // Composant kpiExpirant (CarteKPI)
    private final CarteKPI kpiExpirant = new CarteKPI("Expirent sous 7 jours", "abonnements", Theme.ALERTE);
    // Composant kpiSeances (CarteKPI)
    private final CarteKPI kpiSeances = new CarteKPI("Séances aujourd'hui", "seances", Theme.INFO);
    // Composant kpiFrequentation (CarteKPI)
    private final CarteKPI kpiFrequentation = new CarteKPI("Fréquentation (30 j)", "stats", Theme.SUCCES);
    // Tables
    private final ModeleTable<Seance> modeleSeances = new ModeleTable<>(
            new String[]{"Heure", "Activité", "Salle", "Inscrits"},
            s -> new Object[]{s.getHeure().toString(), s.getActivite().getNom(), s.getSalle(),
                    s.getNbInscrits() + " / " + s.getActivite().getCapacite()});
    // Composant modeleExpirants (ModeleTable<Abonnement>)
    private final ModeleTable<Abonnement> modeleExpirants = new ModeleTable<>(
            new String[]{"Adhérent", "Type", "Fin", "Reste"},
            ab -> new Object[]{ab.getAdherent().getNomComplet(), ab.getType().getLibelle(),
                    Validateur.formater(ab.getDateFin()), ab.joursRestants() + " j"});
    // Graphique des activités les plus suivies
    private final GraphiqueBarres graphique = new GraphiqueBarres(" inscr.", Theme.ACCENT);

    // Constructeur
    public DashboardPanel() {
        // BorderLayout avec 18 px d'écart vertical
        super(new BorderLayout(0, 18));
        // Transparent : on voit le fond de ce qui est derrière
        setOpaque(false);

        // ---- Haut : bannière + KPI ----
        JPanel haut = new JPanel(new BorderLayout(0, 18));
        // Transparent : on voit le fond de ce qui est derrière
        haut.setOpaque(false);
        // Place banniere en haut (NORTH)
        haut.add(banniere, BorderLayout.NORTH);
        // GridLayout 1 ligne x 4 colonnes : 4 cartes de même taille
        JPanel kpis = new JPanel(new GridLayout(1, 4, 18, 0));
        // Transparent : on voit le fond de ce qui est derrière
        kpis.setOpaque(false);
        // Ajoute kpiActifs dans kpis
        kpis.add(kpiActifs);
        // Ajoute kpiExpirant dans kpis
        kpis.add(kpiExpirant);
        // Ajoute kpiSeances dans kpis
        kpis.add(kpiSeances);
        // Ajoute kpiFrequentation dans kpis
        kpis.add(kpiFrequentation);
        // Place kpis au centre (CENTER)
        haut.add(kpis, BorderLayout.CENTER);
        // Place haut en haut (NORTH)
        add(haut, BorderLayout.NORTH);

        // ---- Bas : 3 blocs côte à côte ----
        JPanel bas = new JPanel(new GridLayout(1, 3, 18, 0));
        // Transparent : on voit le fond de ce qui est derrière
        bas.setOpaque(false);
        // Carte « Séances du jour »
        bas.add(bloc("Séances du jour", tableau(modeleSeances)));
        // Carte « Abonnements qui expirent bientôt »
        bas.add(bloc("Abonnements qui expirent bientôt", tableau(modeleExpirants)));
        // Carte « Activités les plus suivies (30 j) »
        bas.add(bloc("Activités les plus suivies (30 j)", graphique));
        // Place bas au centre (CENTER)
        add(bas, BorderLayout.CENTER);
    }

    // Recharge tous les indicateurs
    @Override
    public void rafraichir() {
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Compteurs (requêtes COUNT)
            kpiActifs.setValeur(String.valueOf(statsDAO.adherentsActifs()));
            // Met à jour l'indicateur kpiExpirant
            kpiExpirant.setValeur(String.valueOf(statsDAO.abonnementsExpirantBientot()));
            // Mémorisé : sert aussi au sous-titre de la bannière
            int seancesJour = statsDAO.seancesDuJour();
            // Met à jour l'indicateur kpiSeances
            kpiSeances.setValeur(String.valueOf(seancesJour));
            // Met à jour l'indicateur kpiFrequentation
            kpiFrequentation.setValeur(statsDAO.tauxFrequentation(30) + " %");
            // Listes
            modeleSeances.setLignes(seanceDAO.trouverParPeriode("Aujourd'hui"));
            // Affiche les nouvelles lignes dans le tableau (modeleExpirants)
            modeleExpirants.setLignes(abonnementDAO.expirantDans(7));
            // Charge les données du graphique graphique
            graphique.setDonnees(statsDAO.activitesLesPlusSuivies(30, 6));
            // Sous-titre de la bannière avec la date en français
            String date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH));
            // Date avec majuscule + nombre de séances du jour
            banniere.setTextes("Bienvenue sur FitClub",
                    Character.toUpperCase(date.charAt(0)) + date.substring(1) + "  •  " + seancesJour + " séance(s) au programme");
        } catch (SQLException e) {
            // Affiche l'erreur de base de données et l'écrit dans le journal
            Messages.erreurSQL(this, e);
        }
    }

    // Crée un tableau stylé pour un modèle (méthode générique : accepte n'importe quel ModeleTable<T>)
    private static <T> JTable tableau(ModeleTable<T> modele) {
        // Tableau branché sur le modèle
        JTable table = new JTable(modele);
        // Applique le style de la charte à table
        Theme.styliserTable(table);
        // Renvoie le composant construit
        return table;
    }

    // Carte blanche avec un titre et un contenu (tableau dans un scroll, ou graphique)
    private static CartePanel bloc(String titre, javax.swing.JComponent contenu) {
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
        // Les tableaux vont dans un JScrollPane, le graphique directement
        carte.add(contenu instanceof JTable ? Theme.creerScroll(contenu) : contenu, BorderLayout.CENTER);
        // Renvoie le composant construit
        return carte;
    }

    /**
     * Carte d'indicateur : icône dans une pastille colorée, grande valeur, libellé.
     */
    private static class CarteKPI extends CartePanel {

        // Valeur affichée en grand
        private final JLabel lblValeur = new JLabel("—");

        // Constructeur
        CarteKPI(String libelle, String icone, Color couleur) {
            // Constructeur de la classe mère : panneau en BorderLayout
            super(new BorderLayout(16, 0));
            // Marges intérieures (haut, gauche, bas, droite)
            setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
            // Pastille ronde colorée avec l'icône blanche au centre (classe anonyme qui redessine un JLabel)
            JLabel pastille = new JLabel(Images.icone(icone)) {
                @Override
                protected void paintComponent(Graphics g) {
                    // Copie du pinceau en Graphics2D (plus de fonctions de dessin)
                    Graphics2D g2 = (Graphics2D) g.create();
                    // Anticrénelage : bords lisses
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    // Couleur du pinceau pour la forme suivante
                    g2.setColor(couleur);
                    // Cercle plein (pastille)
                    g2.fillOval(0, 0, getWidth(), getHeight());
                    // Libère la copie du pinceau
                    g2.dispose();
                    // L'icône par-dessus le cercle
                    super.paintComponent(g);
                }
            };
            // Taille souhaitée de pastille
            pastille.setPreferredSize(new Dimension(50, 50));
            // Icône centrée dans la pastille
            pastille.setHorizontalAlignment(JLabel.CENTER);
            // Textes : valeur et libellé empilés
            JPanel textes = new JPanel(new GridLayout(2, 1));
            // Transparent : on voit le fond de ce qui est derrière
            textes.setOpaque(false);
            // Police de lblValeur
            lblValeur.setFont(Theme.CHIFFRE);
            // Couleur du texte de lblValeur
            lblValeur.setForeground(Theme.TEXTE);
            // Libellé
            JLabel lblLibelle = new JLabel(libelle);
            // Couleur du texte de lblLibelle
            lblLibelle.setForeground(Theme.TEXTE_SECONDAIRE);
            // Ajoute lblValeur dans textes
            textes.add(lblValeur);
            // Ajoute lblLibelle dans textes
            textes.add(lblLibelle);
            // Pastille centrée verticalement à gauche
            JPanel gauche = new JPanel(new java.awt.GridBagLayout());
            // Transparent : on voit le fond de ce qui est derrière
            gauche.setOpaque(false);
            // Ajoute pastille dans gauche
            gauche.add(pastille);
            // Place gauche à gauche (WEST)
            add(gauche, BorderLayout.WEST);
            // Place textes au centre (CENTER)
            add(textes, BorderLayout.CENTER);
        }

        // Met à jour la valeur
        void setValeur(String valeur) {
            // Met à jour le texte de lblValeur
            lblValeur.setText(valeur);
        }
    }
}