package ui;

// Dessin
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
// Collections
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JPanel;

/**
 * Graphique en barres HORIZONTALES dessiné à la main avec Graphics2D (aucune bibliothèque externe).
 * Il reçoit une Map « libellé -> nombre » : Map<String, ? extends Number> accepte
 * aussi bien des Integer que des Double (joker de la généricité, Chapitre 2).
 */
public class GraphiqueBarres extends JPanel {

    // Données affichées, dans l'ordre
    private Map<String, ? extends Number> donnees = new LinkedHashMap<>();
    // Texte ajouté après chaque valeur : « », « % », « DT »
    private final String suffixe;
    // Couleur des barres
    private final Color couleur;

    // Constructeur
    public GraphiqueBarres(String suffixe, Color couleur) {
        // Mémorise suffixe dans l'attribut suffixe
        this.suffixe = suffixe;
        // Mémorise couleur dans l'attribut couleur
        this.couleur = couleur;
        // Transparent : on voit le fond de ce qui est derrière
        setOpaque(false);
        // Taille souhaitée du composant
        setPreferredSize(new Dimension(300, 200));
    }

    // Remplace les données et redessine
    public void setDonnees(Map<String, ? extends Number> nouvellesDonnees) {
        // Mémorise nouvellesDonnees dans l'attribut donnees
        this.donnees = nouvellesDonnees;
        // Redessine le composant
        repaint();
    }

    // Dessin
    @Override
    protected void paintComponent(Graphics g) {
        // Copie du pinceau en Graphics2D (plus de fonctions de dessin)
        Graphics2D g2 = (Graphics2D) g.create();
        // Anticrénelage : bords lisses
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Lissage du texte
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        // Police de g2
        g2.setFont(Theme.NORMAL);
        // Mesures de la police (largeur d'un texte, hauteur)
        FontMetrics fm = g2.getFontMetrics();
        // Aucune donnée : message centré
        if (donnees.isEmpty()) {
            // Couleur du pinceau pour la forme suivante
            g2.setColor(Theme.TEXTE_SECONDAIRE);
            // Message affiché quand il n'y a rien
            String vide = "Aucune donnée sur la période";
            // Ecrit le texte à la position (x, y de la ligne de base)
            g2.drawString(vide, (getWidth() - fm.stringWidth(vide)) / 2, getHeight() / 2);
            // Libère la copie du pinceau
            g2.dispose();
            // Sortie immédiate de la méthode
            return;
        }
        // Valeur maximale (pour l'échelle) et largeur du plus long libellé
        double max = 0;
        // Largeur du plus long libellé
        int largeurLibelle = 0;
        // Parcourt chaque couple (libellé, valeur)
        for (Map.Entry<String, ? extends Number> e : donnees.entrySet()) {
            // Garde la plus grande valeur
            max = Math.max(max, e.getValue().doubleValue());
            // Garde la plus grande largeur
            largeurLibelle = Math.max(largeurLibelle, fm.stringWidth(e.getKey()));
        }
        // On évite la division par zéro
        if (max == 0) {
            // Valeur minimale pour l'échelle
            max = 1;
        }
        // Libellés limités au tiers de la largeur
        largeurLibelle = Math.min(largeurLibelle, getWidth() / 3);
        // Hauteur d'une ligne : on répartit la hauteur disponible (entre 22 et 38 px)
        int hauteurLigne = Math.max(22, Math.min(38, getHeight() / donnees.size()));
        // Hauteur de la barre (6 px de marge en haut et en bas)
        int hauteurBarre = hauteurLigne - 12;
        // Place réservée à droite pour le texte de la valeur
        int largeurValeur = 70;
        // Les barres commencent après les libellés
        int xBarre = largeurLibelle + 12;
        // Longueur maximale d'une barre
        int largeurMax = getWidth() - xBarre - largeurValeur;
        // Position verticale de la ligne en cours
        int y = 0;
        // Une ligne par entrée de la Map
        for (Map.Entry<String, ? extends Number> e : donnees.entrySet()) {
            // Valeur en double (Integer ou Double grâce à Number)
            double valeur = e.getValue().doubleValue();
            // Libellé (coupé avec « … » s'il est trop long)
            g2.setColor(Theme.TEXTE);
            // Ecrit le texte à la position (x, y de la ligne de base)
            g2.drawString(couper(e.getKey(), fm, largeurLibelle), 0, y + hauteurLigne / 2 + fm.getAscent() / 2 - 2);
            // Rail gris clair
            g2.setColor(Theme.FOND);
            // Rectangle arrondi plein
            g2.fillRoundRect(xBarre, y + 6, largeurMax, hauteurBarre, hauteurBarre, hauteurBarre);
            // Barre colorée proportionnelle à la valeur
            int largeur = (int) Math.round(largeurMax * valeur / max);
            // Couleur du pinceau pour la forme suivante
            g2.setColor(couleur);
            // Rectangle arrondi plein
            g2.fillRoundRect(xBarre, y + 6, Math.max(hauteurBarre, largeur), hauteurBarre, hauteurBarre, hauteurBarre);
            // Valeur en gras à droite (entier si pas de décimale)
            g2.setColor(Theme.TEXTE);
            // Police de g2
            g2.setFont(Theme.GRAS);
            // Valeur entière sans décimales, sinon 2 décimales, puis le suffixe
            String texte = (valeur == Math.floor(valeur) ? String.valueOf((long) valeur) : String.format("%.2f", valeur)) + suffixe;
            // Ecrit le texte à la position (x, y de la ligne de base)
            g2.drawString(texte, xBarre + largeurMax + 10, y + hauteurLigne / 2 + fm.getAscent() / 2 - 2);
            // Police de g2
            g2.setFont(Theme.NORMAL);
            // Passe à la ligne suivante
            y += hauteurLigne;
        }
        // Libère la copie du pinceau
        g2.dispose();
    }

    // Coupe un texte trop long et ajoute « … »
    private static String couper(String texte, FontMetrics fm, int largeurMax) {
        // Le texte tient déjà
        if (fm.stringWidth(texte) <= largeurMax) {
            // Renvoie le texte tel quel
            return texte;
        }
        // On enlève des caractères tant que ça dépasse
        while (texte.length() > 1 && fm.stringWidth(texte + "…") > largeurMax) {
            // Enlève le dernier caractère
            texte = texte.substring(0, texte.length() - 1);
        }
        // Texte raccourci avec des points de suspension
        return texte + "…";
    }
}