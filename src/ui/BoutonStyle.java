package ui;

// Dessin et événements souris
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import javax.swing.BorderFactory;
import javax.swing.JButton;

/**
 * Bouton moderne aux coins arrondis, avec effet de survol.
 * HERITAGE : BoutonStyle extends JButton, il garde tout le comportement d'un bouton (ActionListener...)
 * et on redéfinit seulement son dessin (paintComponent).
 * Il implémente MouseListener (Chapitre 4) pour savoir quand la souris passe dessus.
 */
public class BoutonStyle extends JButton implements MouseListener {

    // Les 3 variantes possibles
    public enum Variante { PRIMAIRE, SECONDAIRE, DANGER }

    // Variante de ce bouton
    private final Variante variante;
    // Vrai quand la souris est au-dessus
    private boolean survol = false;

    // Constructeur : texte, nom de l'icône (peut être null) et variante
    public BoutonStyle(String texte, String icone, Variante variante) {
        // Constructeur de JButton avec le texte
        super(texte);
        // Mémorise la variante
        this.variante = variante;
        // On dessine nous-mêmes le fond : on désactive celui de Swing
        setContentAreaFilled(false);
        // Pas de cadre de focus pointillé
        setFocusPainted(false);
        // Pas de bordure Swing
        setBorderPainted(false);
        // Marge intérieure
        setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        // Police
        setFont(Theme.GRAS);
        // Curseur « main » au survol
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        // Couleur du texte : blanc sur fond coloré, foncé sur fond blanc
        setForeground(variante == Variante.SECONDAIRE ? Theme.TEXTE : Color.WHITE);
        // Icône éventuelle, de la même couleur que le texte
        if (icone != null) {
            // Version colorée de l'icône
            setIcon(variante == Variante.SECONDAIRE ? Images.icone(icone, Theme.TEXTE) : Images.icone(icone));
            // Espace entre l'icône et le texte
            setIconTextGap(8);
        }
        // Le bouton s'écoute lui-même pour les mouvements de souris
        addMouseListener(this);
    }

    // Raccourci : bouton primaire (orange)
    public BoutonStyle(String texte, String icone) {
        // this(...) appelle l'autre constructeur de la même classe
        this(texte, icone, Variante.PRIMAIRE);
    }

    // Redéfinition du dessin du bouton
    @Override
    protected void paintComponent(Graphics g) {
        // Copie du pinceau en Graphics2D (plus de fonctions de dessin)
        Graphics2D g2 = (Graphics2D) g.create();
        // Anticrénelage : bords arrondis lisses
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Couleur du fond selon la variante, l'état activé et le survol
        g2.setColor(couleurFond());
        // Rectangle arrondi (rayon 10)
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
        // Les boutons secondaires ont une bordure grise
        if (variante == Variante.SECONDAIRE) {
            // Couleur du pinceau pour la forme suivante
            g2.setColor(Theme.BORDURE);
            // Contour arrondi
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
        }
        // Libère la copie du pinceau
        g2.dispose();
        // Laisse JButton dessiner le texte et l'icône par-dessus
        super.paintComponent(g);
    }

    // Choisit la couleur de fond
    private Color couleurFond() {
        // Bouton désactivé : gris
        if (!isEnabled()) {
            // Gris
            return new Color(209, 213, 219);
        }
        // Selon la variante (switch expression)
        return switch (variante) {
            // Orange, plus foncé au survol
            case PRIMAIRE -> survol ? Theme.ACCENT_FONCE : Theme.ACCENT;
            // Rouge, plus foncé au survol
            case DANGER -> survol ? new Color(185, 28, 28) : Theme.DANGER;
            // Blanc, gris très clair au survol
            case SECONDAIRE -> survol ? new Color(243, 244, 246) : Color.WHITE;
        };
    }

    // Taille minimale confortable
    @Override
    public Dimension getPreferredSize() {
        // Taille calculée par Swing
        Dimension d = super.getPreferredSize();
        // Hauteur au moins 38 px
        return new Dimension(d.width, Math.max(38, d.height));
    }

    // ===== Les 5 méthodes OBLIGATOIRES de l'interface MouseListener =====

    // La souris entre sur le bouton
    @Override
    public void mouseEntered(MouseEvent e) {
        // Active le survol
        survol = true;
        // Redessine le bouton
        repaint();
    }

    // La souris sort du bouton
    @Override
    public void mouseExited(MouseEvent e) {
        // Désactive le survol
        survol = false;
        // Redessine
        repaint();
    }

    // Clic complet : rien de spécial (le clic est géré par ActionListener)
    @Override
    public void mouseClicked(MouseEvent e) { }

    // Bouton de la souris enfoncé : rien de spécial
    @Override
    public void mousePressed(MouseEvent e) { }

    // Bouton de la souris relâché : rien de spécial
    @Override
    public void mouseReleased(MouseEvent e) { }
}