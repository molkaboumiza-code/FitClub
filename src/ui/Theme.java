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


public final class Theme {

   
    public static final Color SIDEBAR = new Color(15, 17, 21);
    
    public static final Color SIDEBAR_SURVOL = new Color(30, 33, 41);
    
    public static final Color ACCENT = new Color(255, 77, 46);
    
    public static final Color ACCENT_FONCE = new Color(224, 58, 30);
    
    public static final Color ACCENT_CLAIR = new Color(255, 228, 221);
    
    public static final Color FOND = new Color(244, 245, 247);
   
    public static final Color CARTE = Color.WHITE;
    
    public static final Color TEXTE = new Color(26, 29, 35);
  
    public static final Color TEXTE_SECONDAIRE = new Color(107, 114, 128);
    
    public static final Color BORDURE = new Color(229, 231, 235);
    
    public static final Color LIGNE_PAIRE = new Color(250, 250, 251);
    
    public static final Color SUCCES = new Color(22, 163, 74);
    
    public static final Color ALERTE = new Color(217, 119, 6);
    
    public static final Color DANGER = new Color(220, 38, 38);
    
    public static final Color INFO = new Color(37, 99, 235);

    
    private static final String POLICE = "Segoe UI";
    
    public static final Font TITRE = new Font(POLICE, Font.BOLD, 24);
    
    public static final Font SOUS_TITRE = new Font(POLICE, Font.PLAIN, 13);
   
    public static final Font NORMAL = new Font(POLICE, Font.PLAIN, 13);
    
    public static final Font GRAS = new Font(POLICE, Font.BOLD, 13);
   
    public static final Font PETIT = new Font(POLICE, Font.PLAIN, 11);
    
    public static final Font CHIFFRE = new Font(POLICE, Font.BOLD, 28);



    private Theme() { }



    public static void appliquerGlobal() {
        
        try {
            
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            
            util.Journal.erreur("Look & Feel système indisponible", e);
        }


        UIManager.put("Label.font", NORMAL);


        UIManager.put("Button.font", GRAS);


        UIManager.put("TextField.font", NORMAL);
       
        UIManager.put("ComboBox.font", NORMAL);


        UIManager.put("RadioButton.font", NORMAL);


        UIManager.put("Menu.font", NORMAL);


        UIManager.put("MenuItem.font", NORMAL);


        UIManager.put("OptionPane.messageFont", NORMAL);


        UIManager.put("OptionPane.buttonFont", GRAS);
    }



    public static JTextField creerChamp(int colonnes) {


        JTextField champ = new JTextField(colonnes);


        champ.setFont(NORMAL);


        champ.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDURE),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));


        return champ;
    }

    
    public static void styliserCombo(JComboBox<?> combo) {


        combo.setFont(NORMAL);


        combo.setBackground(Color.WHITE);


        combo.setPreferredSize(new Dimension(combo.getPreferredSize().width, 34));
    }

    
    public static void styliserTable(JTable table) {
        
        table.setRowHeight(36);
        
        table.setFont(NORMAL);
        
        table.setShowVerticalLines(false);
        
        table.setGridColor(BORDURE);
        
        table.setIntercellSpacing(new Dimension(0, 1));


        table.setSelectionBackground(ACCENT_CLAIR);
        
        table.setSelectionForeground(TEXTE);


        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        
        table.setFillsViewportHeight(true);
        
        table.setDefaultRenderer(Object.class, new RenduCellule());
        
        JTableHeader entete = table.getTableHeader();
        
        entete.setReorderingAllowed(false);
        
        entete.setPreferredSize(new Dimension(entete.getPreferredSize().width, 40));
       
        entete.setDefaultRenderer(new RenduEntete());
    }

    
    public static void largeursColonnes(JTable table, int... largeurs) {


        for (int i = 0; i < largeurs.length && i < table.getColumnCount(); i++) {


            table.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }
    }



    public static JScrollPane creerScroll(JComponent composant) {


        JScrollPane scroll = new JScrollPane(composant);
        
        scroll.setBorder(BorderFactory.createEmptyBorder());
       
        scroll.getViewport().setBackground(CARTE);
        
        scroll.getVerticalScrollBar().setUnitIncrement(16);
       
        return scroll;
    }

    
    public static JPanel creerEntete(String titre, String sousTitre, JComponent... actions) {


        JPanel entete = new JPanel(new BorderLayout());


        entete.setOpaque(false);
        
        entete.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));
        
        JPanel textes = new JPanel();
        
        textes.setLayout(new BoxLayout(textes, BoxLayout.Y_AXIS));
        
        textes.setOpaque(false);
        
        JLabel lblTitre = new JLabel(titre);
        
        lblTitre.setFont(TITRE);
        
        lblTitre.setForeground(TEXTE);
        
        JLabel lblSousTitre = new JLabel(sousTitre);
        
        lblSousTitre.setFont(SOUS_TITRE);
       
        lblSousTitre.setForeground(TEXTE_SECONDAIRE);
        
        textes.add(lblTitre);
        
        textes.add(lblSousTitre);
       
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
            case "Actif", "Présent", "Disponible" -> { return SUCCES; }
            // Ces textes d'état s'affichent dans la couleur ALERTE
            case "Expire bientôt", "Suspendu", "À venir", "Presque complète" -> { return ALERTE; }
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