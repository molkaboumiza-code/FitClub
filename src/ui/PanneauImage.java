package ui;

// Dessin
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;

/**
 * Bannière photo : l'image remplit le panneau, un dégradé sombre la recouvre à gauche
 * pour que le titre blanc reste lisible. Utilisée en haut du tableau de bord, des statistiques
 * et sur l'écran de démarrage.
 */
public class PanneauImage extends JPanel {

    // Nom de l'image dans resources/images
    private final String image;
    // Textes affichés sur la photo
    private String titre;
    // Sous-titre affiché sous le titre (modifiable par setTextes)
    private String sousTitre;
    // Rayon des coins (0 = coins droits)
    private final int rayon;

    // Constructeur
    public PanneauImage(String image, String titre, String sousTitre, int hauteur, int rayon) {
        // Mémorise les paramètres
        this.image = image;
        // Mémorise titre dans l'attribut titre
        this.titre = titre;
        // Mémorise sousTitre dans l'attribut sousTitre
        this.sousTitre = sousTitre;
        // Mémorise rayon dans l'attribut rayon
        this.rayon = rayon;
        // Transparent : on dessine tout nous-mêmes
        setOpaque(false);
        // Hauteur imposée, largeur libre
        setPreferredSize(new Dimension(600, hauteur));
    }

    // Change les textes puis redessine
    public void setTextes(String titre, String sousTitre) {
        // Nouveaux textes
        this.titre = titre;
        // Mémorise sousTitre dans l'attribut sousTitre
        this.sousTitre = sousTitre;
        // Redessine le panneau
        repaint();
    }

    // Dessin du panneau
    @Override
    protected void paintComponent(Graphics g) {
        // Copie du pinceau
        Graphics2D g2 = (Graphics2D) g.create();
        // Anticrénelage des formes et du texte
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Lissage du texte
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        // Dimensions actuelles
        int l = getWidth();
        // Dimension actuelle du composant
        int h = getHeight();
        // On limite le dessin à un rectangle arrondi (les coins de la photo sont coupés) ; clip() = intersection
        g2.clip(new RoundRectangle2D.Float(0, 0, l, h, rayon, rayon));
        // La photo en mode couverture
        Images.dessinerCouverture(g2, Images.image(image), 0, 0, l, h);
        // Dégradé : noir à 85 % à gauche -> presque transparent aux 2/3
        g2.setPaint(new GradientPaint(0, 0, new Color(10, 12, 16, 220), l * 0.66f, 0, new Color(10, 12, 16, 30)));
        // Remplit tout le panneau avec le dégradé
        g2.fillRect(0, 0, l, h);
        // Petite barre orange décorative
        g2.setColor(Theme.ACCENT);
        // Rectangle arrondi plein
        g2.fillRoundRect(32, h / 2 - 34, 46, 5, 5, 5);
        // Titre en blanc, grande police grasse
        g2.setColor(Color.WHITE);
        // Police de g2
        g2.setFont(new Font("Segoe UI", Font.BOLD, 28));
        // Ecrit le texte à la position (x, y de la ligne de base)
        g2.drawString(titre, 32, h / 2 + 4);
        // Sous-titre en gris clair
        g2.setColor(new Color(220, 223, 228));
        // Police de g2
        g2.setFont(Theme.SOUS_TITRE.deriveFont(14f));
        // Ecrit le texte à la position (x, y de la ligne de base)
        g2.drawString(sousTitre, 32, h / 2 + 30);
        // Libère la copie
        g2.dispose();
    }
}