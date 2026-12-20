package ui;

// Classes AWT : couleurs, polices, layouts, composants de base
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
// Classes Swing
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/**
 * Charte graphique de FitClub : toutes les couleurs, polices et méthodes de style
 * sont centralisées ici. Pour changer le look de toute l'appli, on ne modifie que ce fichier.
 */
public final class Theme {

    // ======================= COULEURS =======================
    // Barre latérale très sombre
    public static final Color SIDEBAR = new Color(15, 17, 21);
    // Survol d'un bouton de la barre latérale
    public static final Color SIDEBAR_SURVOL = new Color(30, 33, 41);
    // Couleur d'accent (orange énergique, identité de la salle)
    public static final Color ACCENT = new Color(255, 77, 46);
    // Accent plus foncé pour le survol des boutons
    public static final Color ACCENT_FONCE = new Color(224, 58, 30);
    // Accent très clair : sélection dans les tableaux
    public static final Color ACCENT_CLAIR = new Color(255, 228, 221);
    // Fond général de la zone de contenu
    public static final Color FOND = new Color(244, 245, 247);
    // Fond des cartes
    public static final Color CARTE = Color.WHITE;
    // Texte principal
    public static final Color TEXTE = new Color(26, 29, 35);
    // Texte secondaire (sous-titres, légendes)
    public static final Color TEXTE_SECONDAIRE = new Color(107, 114, 128);
    // Bordures fines
    public static final Color BORDURE = new Color(229, 231, 235);
    // Ligne paire des tableaux (effet zébré)
    public static final Color LIGNE_PAIRE = new Color(250, 250, 251);
    // Couleurs d'état
    public static final Color SUCCES = new Color(22, 163, 74);
    // Couleur ALERTE
    public static final Color ALERTE = new Color(217, 119, 6);
    // Couleur DANGER
    public static final Color DANGER = new Color(220, 38, 38);
    // Couleur INFO
    public static final Color INFO = new Color(37, 99, 235);

    // ======================= POLICES =======================
    // Police principale (Segoe UI sous Windows ; Java la remplace automatiquement si elle manque)
    private static final String POLICE = "Segoe UI";
    // Police TITRE
    public static final Font TITRE = new Font(POLICE, Font.BOLD, 24);
    // Police SOUS_TITRE
    public static final Font SOUS_TITRE = new Font(POLICE, Font.PLAIN, 13);
    // Police NORMAL
    public static final Font NORMAL = new Font(POLICE, Font.PLAIN, 13);
    // Police GRAS
    public static final Font GRAS = new Font(POLICE, Font.BOLD, 13);
    // Police PETIT
    public static final Font PETIT = new Font(POLICE, Font.PLAIN, 11);
    // Police CHIFFRE
    public static final Font CHIFFRE = new Font(POLICE, Font.BOLD, 28);

    // Constructeur privé : classe utilitaire
    private Theme() { }

    // Réglages globaux à appeler UNE fois au démarrage, avant de créer les fenêtres
    public static void appliquerGlobal() {
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Look & Feel du système (Windows sous Windows) : listes et champs natifs
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Si ça échoue, Swing garde son look par défaut : pas grave, on continue
            util.Journal.erreur("Look & Feel système indisponible", e);
        }
        // Polices par défaut des composants standards
        UIManager.put("Label.font", NORMAL);
        // Police par défaut des Button (font)
        UIManager.put("Button.font", GRAS);
        // Police par défaut des TextField (font)
        UIManager.put("TextField.font", NORMAL);
        // Police par défaut des ComboBox (font)
        UIManager.put("ComboBox.font", NORMAL);
        // Police par défaut des RadioButton (font)
        UIManager.put("RadioButton.font", NORMAL);
        // Police par défaut des Menu (font)
        UIManager.put("Menu.font", NORMAL);
        // Police par défaut des MenuItem (font)
        UIManager.put("MenuItem.font", NORMAL);
        // Police par défaut des OptionPane (messageFont)
        UIManager.put("OptionPane.messageFont", NORMAL);
        // Police par défaut des OptionPane (buttonFont)
        UIManager.put("OptionPane.buttonFont", GRAS);
    }

    // Crée un champ de saisie stylé
    public static JTextField creerChamp(int colonnes) {
        // Champ avec la largeur demandée
        JTextField champ = new JTextField(colonnes);
        // Police
        champ.setFont(NORMAL);
        // Bordure : ligne grise + marge intérieure de 8 px
        champ.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDURE),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        // Renvoie le champ prêt à l'emploi
        return champ;
    }

    // Applique le style à une liste déroulante (méthode générique : JComboBox<?> accepte tout type)
    public static void styliserCombo(JComboBox<?> combo) {
        // Police
        combo.setFont(NORMAL);
        // Fond blanc
        combo.setBackground(Color.WHITE);
        // Hauteur confortable
        combo.setPreferredSize(new Dimension(combo.getPreferredSize().width, 34));
    }

    // Applique le style « pro » à un tableau
    public static void styliserTable(JTable table) {
        // Lignes hautes et aérées
        table.setRowHeight(36);
        // Police des cellules
        table.setFont(NORMAL);
        // Pas de quadrillage vertical, seulement des lignes horizontales discrètes
        table.setShowVerticalLines(false);
        // Couleur des lignes de séparation
        table.setGridColor(BORDURE);
        // Pas d'espace entre les cellules
        table.setIntercellSpacing(new Dimension(0, 1));
        // Couleurs de sélection
        table.setSelectionBackground(ACCENT_CLAIR);
        // Texte de la ligne sélectionnée
        table.setSelectionForeground(TEXTE);
        // On n'autorise qu'une ligne sélectionnée à la fois
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        // Le tableau occupe toute la hauteur disponible (fond blanc même s'il y a peu de lignes)
        table.setFillsViewportHeight(true);
        // Rendu personnalisé pour toutes les cellules
        table.setDefaultRenderer(Object.class, new RenduCellule());
        // En-tête des colonnes
        JTableHeader entete = table.getTableHeader();
        // On interdit de déplacer les colonnes à la souris
        entete.setReorderingAllowed(false);
        // Hauteur de l'en-tête
        entete.setPreferredSize(new Dimension(entete.getPreferredSize().width, 40));
        // Rendu personnalisé de l'en-tête
        entete.setDefaultRenderer(new RenduEntete());
    }

    // Fixe la largeur préférée de chaque colonne (proportions relatives entre colonnes)
    public static void largeursColonnes(JTable table, int... largeurs) {
        // Parcours des largeurs reçues, colonne par colonne
        for (int i = 0; i < largeurs.length && i < table.getColumnCount(); i++) {
            // getColumnModel().getColumn(i) : la colonne n° i
            table.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }
    }

    // Met un composant dans un JScrollPane sans bordure et à fond blanc
    public static JScrollPane creerScroll(JComponent composant) {
        // Barres de défilement automatiques
        JScrollPane scroll = new JScrollPane(composant);
        // Pas de bordure (la carte qui l'entoure en a déjà une)
        scroll.setBorder(BorderFactory.createEmptyBorder());
        // Fond blanc
        scroll.getViewport().setBackground(CARTE);
        // Défilement plus rapide à la molette
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        // Renvoie le scroll
        return scroll;
    }

    // En-tête de page : titre + sous-titre à gauche, boutons d'action à droite
    // « JComponent... actions » = nombre variable de paramètres (varargs)
    public static JPanel creerEntete(String titre, String sousTitre, JComponent... actions) {
        // Panneau principal en BorderLayout
        JPanel entete = new JPanel(new BorderLayout());
        // Transparent : on voit le fond gris derrière
        entete.setOpaque(false);
        // Marge sous l'en-tête
        entete.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));
        // Bloc des textes, empilés verticalement (BoxLayout)
        JPanel textes = new JPanel();
        // BoxLayout vertical : les composants s'empilent de haut en bas
        textes.setLayout(new BoxLayout(textes, BoxLayout.Y_AXIS));
        // Transparent : on voit le fond de ce qui est derrière
        textes.setOpaque(false);
        // Titre
        JLabel lblTitre = new JLabel(titre);
        // Police de lblTitre
        lblTitre.setFont(TITRE);
        // Couleur du texte de lblTitre
        lblTitre.setForeground(TEXTE);
        // Sous-titre
        JLabel lblSousTitre = new JLabel(sousTitre);
        // Police de lblSousTitre
        lblSousTitre.setFont(SOUS_TITRE);
        // Couleur du texte de lblSousTitre
        lblSousTitre.setForeground(TEXTE_SECONDAIRE);
        // Ajout des deux libellés
        textes.add(lblTitre);
        // Ajoute lblSousTitre dans textes
        textes.add(lblSousTitre);
        // Bloc des boutons aligné à droite (FlowLayout)
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        // Transparent : on voit le fond de ce qui est derrière
        boutons.setOpaque(false);
        // Boucle foreach sur le tableau de composants reçu
        for (JComponent action : actions) {
            // Ajoute chaque bouton
            boutons.add(action);
        }
        // Textes à gauche (WEST), boutons à droite (EAST)
        entete.add(textes, BorderLayout.WEST);
        // Place boutons à droite (EAST)
        entete.add(boutons, BorderLayout.EAST);
        // Renvoie l'en-tête construit
        return entete;
    }

    // Couleur associée à un texte d'état (utilisée par le rendu des cellules)
    public static Color couleurEtat(String valeur) {
        // switch sur une String (Java 7+), syntaxe flèche (Java 14+)
        switch (valeur) {
            // Ces textes d'état s'affichent dans la couleur SUCCES
            case "Actif", "Présent", "Libre" -> { return SUCCES; }
            // Ces textes d'état s'affichent dans la couleur ALERTE
            case "Expire bientôt", "Suspendu", "À venir", "Presque plein" -> { return ALERTE; }
            // Ces textes d'état s'affichent dans la couleur DANGER
            case "Expiré", "Résilié", "Complète", "Absent" -> { return DANGER; }
            // Ces textes d'état s'affichent dans la couleur TEXTE_SECONDAIRE
            case "Inactif", "Inscrit" -> { return TEXTE_SECONDAIRE; }
            // Texte non reconnu : pas de couleur particulière
            default -> { return null; }
        }
    }

    /**
     * Rendu des cellules : lignes zébrées, marge intérieure, et textes d'état colorés avec une pastille.
     * Classe interne STATIQUE : elle n'a pas besoin d'un objet Theme pour exister.
     */
    static class RenduCellule extends DefaultTableCellRenderer {
        // Méthode appelée par JTable pour dessiner CHAQUE cellule
        @Override
        public Component getTableCellRendererComponent(JTable table, Object valeur, boolean selection,
                                                       boolean focus, int ligne, int colonne) {
            // Rendu standard (crée le JLabel avec le texte)
            super.getTableCellRendererComponent(table, valeur, selection, false, ligne, colonne);
            // Marge intérieure gauche/droite
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
            // Fond : couleur de sélection, sinon alternance blanc / gris très clair
            if (!selection) {
                // Couleur de fond
                setBackground(ligne % 2 == 0 ? CARTE : LIGNE_PAIRE);
            }
            // Texte de la cellule (chaîne vide si null)
            String texte = (valeur == null) ? "" : valeur.toString();
            // Couleur éventuelle liée à l'état
            Color couleur = couleurEtat(texte);
            // Si c'est un état connu : texte coloré, gras, avec une pastille ●
            if (couleur != null) {
                // Texte dans la couleur de l'état
                setForeground(couleur);
                // Police grasse
                setFont(GRAS);
                // Pastille ● devant le texte
                setText("●  " + texte);
            } else {
                // Sinon : texte normal
                setForeground(TEXTE);
                // Police normale
                setFont(NORMAL);
            }
            // Renvoie le composant à dessiner
            return this;
        }
    }

    /**
     * Rendu de l'en-tête des colonnes : fond gris clair, texte gras en majuscules.
     */
    static class RenduEntete extends DefaultTableCellRenderer {
        // Appelée pour chaque case de l'en-tête
        @Override
        public Component getTableCellRendererComponent(JTable table, Object valeur, boolean selection,
                                                       boolean focus, int ligne, int colonne) {
            // Rendu standard
            super.getTableCellRendererComponent(table, valeur, false, false, ligne, colonne);
            // Texte en majuscules
            setText(valeur == null ? "" : valeur.toString().toUpperCase());
            // Petite police grasse
            setFont(new Font(POLICE, Font.BOLD, 11));
            // Couleurs
            setForeground(TEXTE_SECONDAIRE);
            // Couleur de fond
            setBackground(new Color(249, 250, 251));
            // Aligné à gauche
            setHorizontalAlignment(SwingConstants.LEFT);
            // Trait gris en bas + marge intérieure
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, BORDURE),
                    BorderFactory.createEmptyBorder(0, 14, 0, 14)));
            // Renvoie le composant
            return this;
        }
    }
}