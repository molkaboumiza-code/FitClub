package ui;

// Dessin
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
// Fichiers
import java.io.File;
import java.io.IOException;
// Collections : cache des images déjà chargées
import java.util.HashMap;
import java.util.Map;
// Lecture d'images
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import util.Journal;

/**
 * Chargement des photos et icônes depuis le dossier resources.
 * Pour mettre de VRAIES photos : dépose par exemple « yoga.jpg » dans resources/images.
 * Les .jpg sont cherchés en premier, ils remplacent donc automatiquement les visuels .png fournis.
 */
public final class Images {

    // Dossier des photos
    private static final String DOSSIER_IMAGES = "resources/images/";
    // Dossier des icônes
    private static final String DOSSIER_ICONES = "resources/icons/";
    // Extensions essayées dans cet ordre
    private static final String[] EXTENSIONS = {".jpg", ".jpeg", ".png"};
    // Cache : une image n'est lue sur le disque qu'une seule fois (Map nom -> image)
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();

    // Constructeur privé : classe utilitaire
    private Images() { }

    // Renvoie l'image demandée, ou l'image « defaut », ou null si rien n'est trouvé
    public static BufferedImage image(String nom) {
        // Déjà en cache : on la renvoie directement
        if (CACHE.containsKey(nom)) {
            // get renvoie l'image mémorisée
            return CACHE.get(nom);
        }
        // Image trouvée (null au départ)
        BufferedImage resultat = null;
        // On essaie chaque extension
        for (String extension : EXTENSIONS) {
            // Fichier candidat
            File fichier = new File(DOSSIER_IMAGES + nom + extension);
            // S'il existe sur le disque
            if (fichier.exists()) {
                // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
                try {
                    // ImageIO.read décode le fichier (flux d'octets, Chapitre 3)
                    resultat = ImageIO.read(fichier);
                    // On arrête de chercher
                    break;
                } catch (IOException e) {
                    // Fichier corrompu : on le note et on essaie l'extension suivante
                    Journal.erreur("Image illisible : " + fichier.getPath(), e);
                }
            }
        }
        // Rien trouvé : on se rabat sur l'image par défaut (sauf si c'est déjà elle)
        if (resultat == null && !nom.equals("defaut")) {
            // Appel récursif avec « defaut »
            resultat = image("defaut");
        }
        // On mémorise dans le cache
        CACHE.put(nom, resultat);
        // On renvoie l'image
        return resultat;
    }

    // Icône blanche (barre latérale, boutons colorés)
    public static ImageIcon icone(String nom) {
        // Fichier de l'icône
        File fichier = new File(DOSSIER_ICONES + nom + ".png");
        // Si le fichier n'existe pas, pas d'icône (le bouton affichera juste le texte)
        return fichier.exists() ? new ImageIcon(fichier.getPath()) : null;
    }

    // Icône recolorée (ex : icône grise pour un bouton blanc)
    public static ImageIcon icone(String nom, Color couleur) {
        // Icône d'origine
        ImageIcon origine = icone(nom);
        // Pas d'icône : rien à colorer
        if (origine == null) {
            // On renvoie null
            return null;
        }
        // Nouvelle image transparente de même taille
        BufferedImage copie = new BufferedImage(origine.getIconWidth(), origine.getIconHeight(),
                BufferedImage.TYPE_INT_ARGB);
        // Pinceau pour dessiner dans la copie
        Graphics2D g = copie.createGraphics();
        // On dessine l'icône blanche
        g.drawImage(origine.getImage(), 0, 0, null);
        // SRC_IN : la couleur ne remplit que les pixels non transparents
        g.setComposite(AlphaComposite.SrcIn);
        // Couleur voulue
        g.setColor(couleur);
        // Remplit toute la surface (seule la forme de l'icône est colorée)
        g.fillRect(0, 0, copie.getWidth(), copie.getHeight());
        // Libère le pinceau
        g.dispose();
        // Renvoie la nouvelle icône
        return new ImageIcon(copie);
    }

    // Dessine l'image en mode « couverture » : elle remplit la zone sans être déformée (comme en CSS)
    public static void dessinerCouverture(Graphics2D g, BufferedImage image, int x, int y, int largeur, int hauteur) {
        // Pas d'image : fond sombre uni
        if (image == null) {
            // Couleur du pinceau pour la forme suivante
            g.setColor(Theme.SIDEBAR);
            // Remplit le rectangle
            g.fillRect(x, y, largeur, hauteur);
            // Fin de la méthode
            return;
        }
        // Echelle nécessaire pour couvrir la zone dans les deux directions (on prend la plus grande)
        double echelle = Math.max((double) largeur / image.getWidth(), (double) hauteur / image.getHeight());
        // Taille de l'image une fois agrandie / réduite
        int l = (int) Math.ceil(image.getWidth() * echelle);
        // Hauteur après mise à l'échelle
        int h = (int) Math.ceil(image.getHeight() * echelle);
        // Interpolation de qualité pour éviter les pixels visibles
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        // On centre l'image : ce qui dépasse est coupé
        g.drawImage(image, x + (largeur - l) / 2, y + (hauteur - h) / 2, l, h, null);
    }
}