package ui;

// Dessin
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

/**
 * Carte blanche aux coins arrondis : conteneur de base de tous les blocs de l'interface.
 * C'est un JPanel normal (on lui donne n'importe quel layout), seul le fond change.
 */
public class CartePanel extends JPanel {

    // Rayon des coins arrondis
    private static final int RAYON = 16;

    // Constructeur : on choisit le gestionnaire de placement
    public CartePanel(LayoutManager layout) {
        // Constructeur de JPanel avec le layout
        super(layout);
        // Transparent : c'est paintComponent qui dessine le fond arrondi
        setOpaque(false);
        // Marge intérieure de 16 px
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
    }

    // Dessine le fond arrondi avec une fine bordure
    @Override
    protected void paintComponent(Graphics g) {
        // Copie du pinceau
        Graphics2D g2 = (Graphics2D) g.create();
        // Bords lisses
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Fond blanc
        g2.setColor(Theme.CARTE);
        // Rectangle arrondi plein
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RAYON, RAYON);
        // Bordure grise très claire
        g2.setColor(Theme.BORDURE);
        // Contour arrondi
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RAYON, RAYON);
        // Libère la copie
        g2.dispose();
        // Dessin standard des enfants
        super.paintComponent(g);
    }
}