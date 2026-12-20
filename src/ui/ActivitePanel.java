package ui;

// AWT
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.sql.SQLException;
// Collections
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
// Swing
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import dao.ActiviteDAO;
import model.Activite;
import util.RegleMetierException;

/**
 * Page « Activités » : une CARTE AVEC PHOTO par activité, en grille de 3 colonnes.
 * Chaque carte affiche la photo, le type, le coach, la durée, la capacité, le tarif,
 * et deux boutons Modifier / Supprimer.
 */
public class ActivitePanel extends JPanel implements Rafraichissable {

    // DAO
    private final ActiviteDAO dao = new ActiviteDAO();
    // Grille des cartes (dans un panneau qui suit la largeur de la fenêtre)
    private final GrilleDefilante grille = new GrilleDefilante();
    // Filtres
    private final JTextField txtRecherche = Theme.creerChamp(22);
    // Liste déroulante cmbType (contient des String)
    private final JComboBox<String> cmbType = new JComboBox<>();
    // Libellé lblCompteur, mis à jour par le code
    private final JLabel lblCompteur = new JLabel();
    // Evite de relancer la recherche pendant qu'on remplit la liste des types
    private boolean chargementTypes = false;

    // Constructeur
    public ActivitePanel() {
        // Constructeur de la classe mère : panneau en BorderLayout
        super(new BorderLayout());
        // Transparent : on voit le fond de ce qui est derrière
        setOpaque(false);
        // Bouton de création
        BoutonStyle btnAjouter = new BoutonStyle("Nouvelle activité", "ajouter");
        // Lambda : ouvre le formulaire vide
        btnAjouter.addActionListener(e -> ouvrirFormulaire(null));
        // En-tête de page (titre, sous-titre, boutons) placé en haut
        add(Theme.creerEntete("Activités", "Le catalogue des cours, leur coach référent et leur capacité.", btnAjouter),
                BorderLayout.NORTH);

        // Barre de filtres dans une carte
        CartePanel barre = new CartePanel(new BorderLayout());
        // Marges intérieures (haut, gauche, bas, droite)
        barre.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        // Panneau filtres en FlowLayout
        JPanel filtres = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        // Transparent : on voit le fond de ce qui est derrière
        filtres.setOpaque(false);
        // Icône loupe grise devant le champ de recherche
        filtres.add(new JLabel(Images.icone("chercher", Theme.TEXTE_SECONDAIRE)));
        // Ajoute txtRecherche dans filtres
        filtres.add(txtRecherche);
        // Ajoute cmbType dans filtres
        filtres.add(cmbType);
        // Info-bulle affichée au survol de txtRecherche
        txtRecherche.setToolTipText("Rechercher par nom d'activité ou nom du coach");
        // Couleur du texte de lblCompteur
        lblCompteur.setForeground(Theme.TEXTE_SECONDAIRE);
        // Place filtres à gauche (WEST)
        barre.add(filtres, BorderLayout.WEST);
        // Place lblCompteur à droite (EAST)
        barre.add(lblCompteur, BorderLayout.EAST);
        // Largeur de référence : la liste est vide à la création, Swing ne peut pas deviner sa taille
        cmbType.setPrototypeDisplayValue("Cross-training      ");
        // Applique le style de la charte à cmbType
        Theme.styliserCombo(cmbType);

        // Grille : 3 colonnes, écart de 18 px
        grille.setLayout(new GridLayout(0, 3, 18, 18));
        // Transparent : on voit le fond de ce qui est derrière
        grille.setOpaque(false);
        // Marges intérieures (haut, gauche, bas, droite)
        grille.setBorder(BorderFactory.createEmptyBorder(18, 0, 4, 0));
        // Défilement vertical
        JScrollPane scroll = new JScrollPane(grille);
        // Marges intérieures (haut, gauche, bas, droite)
        scroll.setBorder(BorderFactory.createEmptyBorder());
        // Transparent : on voit le fond de ce qui est derrière
        scroll.setOpaque(false);
        // Zone visible transparente aussi
        scroll.getViewport().setOpaque(false);
        // Défilement plus rapide à la molette
        scroll.getVerticalScrollBar().setUnitIncrement(18);

        // Centre de la page : filtres + grille
        JPanel centre = new JPanel(new BorderLayout());
        // Transparent : on voit le fond de ce qui est derrière
        centre.setOpaque(false);
        // Place barre en haut (NORTH)
        centre.add(barre, BorderLayout.NORTH);
        // Place scroll au centre (CENTER)
        centre.add(scroll, BorderLayout.CENTER);
        // Place centre au centre (CENTER)
        add(centre, BorderLayout.CENTER);

        // Evénements des filtres
        txtRecherche.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                // Recharge les données affichées
                afficherCartes();
            }
        });
        // Changement de type : lambda sur plusieurs lignes
        cmbType.addActionListener(e -> {
            // Ignoré pendant le remplissage de la liste
            if (!chargementTypes) {
                // Recharge les données affichées
                afficherCartes();
            }
        });
    }

    // Recharge la liste des types puis les cartes
    @Override
    public void rafraichir() {
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Mémorise le type choisi pour le remettre après rechargement
            Object choix = cmbType.getSelectedItem();
            // TreeSet : types triés et uniques, calculés à partir des activités
            Set<String> types = new TreeSet<>();
            // Parcourt toutes les activités
            for (Activite a : dao.trouverTous()) {
                // Le TreeSet ignore les doublons et trie automatiquement
                types.add(a.getType());
            }
            // Remplit la liste déroulante
            chargementTypes = true;
            // Vide la liste avant de la remplir
            cmbType.removeAllItems();
            // Ajoute un élément à la liste cmbType
            cmbType.addItem("Tous les types");
            // Ajoute chaque type trié
            for (String t : types) {
                // Ajoute un élément à la liste cmbType
                cmbType.addItem(t);
            }
            // Sélectionne la bonne valeur dans cmbType
            cmbType.setSelectedItem(choix == null ? "Tous les types" : choix);
            // chargementTypes passe à false
            chargementTypes = false;
            // Cartes
            afficherCartes();
        } catch (SQLException e) {
            // chargementTypes passe à false
            chargementTypes = false;
            // Affiche l'erreur de base de données et l'écrit dans le journal
            Messages.erreurSQL(this, e);
        }
    }

    // Reconstruit toutes les cartes selon les filtres
    private void afficherCartes() {
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Recherche selon le texte saisi et le type choisi
            List<Activite> liste = dao.rechercher(txtRecherche.getText().trim(), (String) cmbType.getSelectedItem());
            // On vide la grille
            grille.removeAll();
            // Une carte par activité
            for (Activite a : liste) {
                // Crée la carte de l'activité et l'ajoute à la grille
                grille.add(new CarteActivite(a));
            }
            // Recalcul de la mise en page puis redessin
            grille.revalidate();
            // Redessine la grille
            grille.repaint();
            // Met à jour le texte de lblCompteur
            lblCompteur.setText(liste.size() + " activité(s)");
        } catch (SQLException e) {
            // Affiche l'erreur de base de données et l'écrit dans le journal
            Messages.erreurSQL(this, e);
        }
    }

    // Ouvre le formulaire (null = création)
    private void ouvrirFormulaire(Activite activite) {
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Formulaire modal ; true si l'enregistrement a réussi
            if (new ActiviteDialog(SwingUtilities.getWindowAncestor(this), activite).afficher()) {
                // Recharge les données affichées
                rafraichir();
            }
        } catch (SQLException e) {
            // Affiche l'erreur de base de données et l'écrit dans le journal
            Messages.erreurSQL(this, e);
        }
    }

    // Supprime après confirmation
    private void supprimer(Activite a) {
        // Réponse Non : on s'arrête
        if (!Messages.confirmer(this, "Supprimer l'activité « " + a.getNom() + " » ?\n"
                + "Toutes ses séances et inscriptions seront aussi supprimées.")) {
            // Sortie immédiate de la méthode
            return;
        }
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Suppression en base (les séances partent en cascade)
            dao.supprimer(a.getId());
            // Recharge les données affichées
            rafraichir();
        } catch (SQLException e) {
            // Affiche l'erreur de base de données et l'écrit dans le journal
            Messages.erreurSQL(this, e);
        } catch (RegleMetierException e) {
            // Affiche le message de la règle métier non respectée
            Messages.avertissement(this, e.getMessage());
        }
    }

    /**
     * Carte d'une activité. Classe INTERNE (non statique) : elle peut appeler
     * ouvrirFormulaire() et supprimer() de la page qui la contient.
     */
    private class CarteActivite extends CartePanel {

        // Constructeur
        CarteActivite(Activite a) {
            // Constructeur de la classe mère : panneau en BorderLayout
            super(new BorderLayout());
            // Pas de marge : la photo va jusqu'aux bords
            setBorder(BorderFactory.createEmptyBorder());
            // ---- Photo en haut ----
            add(new PhotoActivite(a), BorderLayout.NORTH);
            // ---- Corps : textes empilés ----
            JPanel corps = new JPanel();
            // BoxLayout vertical : les composants s'empilent de haut en bas
            corps.setLayout(new BoxLayout(corps, BoxLayout.Y_AXIS));
            // Transparent : on voit le fond de ce qui est derrière
            corps.setOpaque(false);
            // Marges intérieures (haut, gauche, bas, droite)
            corps.setBorder(BorderFactory.createEmptyBorder(12, 16, 6, 16));
            // Libellé
            JLabel lblNom = new JLabel(a.getNom());
            // Police de lblNom
            lblNom.setFont(new Font("Segoe UI", Font.BOLD, 16));
            // Couleur du texte de lblNom
            lblNom.setForeground(Theme.TEXTE);
            // Libellé
            JLabel lblCoach = new JLabel("Coach : " + a.getNomCoach());
            // Couleur du texte de lblCoach
            lblCoach.setForeground(a.getCoach() == null ? Theme.ALERTE : Theme.TEXTE_SECONDAIRE);
            // Libellé
            JLabel lblInfos = new JLabel(a.getDureeMinutes() + " min   •   " + a.getCapacite() + " places   •   "
                    + String.format("%.2f DT", a.getTarif()));
            // Couleur du texte de lblInfos
            lblInfos.setForeground(Theme.TEXTE_SECONDAIRE);
            // Ajoute lblNom dans corps
            corps.add(lblNom);
            // Espace vertical (Glue = espace extensible qui pousse vers le bas)
            corps.add(javax.swing.Box.createVerticalStrut(4));
            // Ajoute lblCoach dans corps
            corps.add(lblCoach);
            // Espace vertical (Glue = espace extensible qui pousse vers le bas)
            corps.add(javax.swing.Box.createVerticalStrut(2));
            // Ajoute lblInfos dans corps
            corps.add(lblInfos);
            // Place corps au centre (CENTER)
            add(corps, BorderLayout.CENTER);
            // ---- Pied : boutons ----
            JPanel pied = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            // Transparent : on voit le fond de ce qui est derrière
            pied.setOpaque(false);
            // Marges intérieures (haut, gauche, bas, droite)
            pied.setBorder(BorderFactory.createEmptyBorder(4, 12, 14, 12));
            // Bouton « Modifier » de la carte
            BoutonStyle btnModifier = new BoutonStyle("Modifier", "modifier", BoutonStyle.Variante.SECONDAIRE);
            // Bouton « corbeille » de la carte
            BoutonStyle btnSupprimer = new BoutonStyle("", "supprimer", BoutonStyle.Variante.DANGER);
            // Info-bulle affichée au survol de btnSupprimer
            btnSupprimer.setToolTipText("Supprimer l'activité");
            // Lambdas : « a » est l'activité de CETTE carte
            btnModifier.addActionListener(e -> ouvrirFormulaire(a));
            // Lambda : au clic / changement de btnSupprimer, exécute supprimer(a)
            btnSupprimer.addActionListener(e -> supprimer(a));
            // Ajoute btnModifier dans pied
            pied.add(btnModifier);
            // Ajoute btnSupprimer dans pied
            pied.add(btnSupprimer);
            // Place pied en bas (SOUTH)
            add(pied, BorderLayout.SOUTH);
        }
    }

    /**
     * Zone photo d'une carte : image en couverture, coins du haut arrondis, badge du type.
     */
    private static class PhotoActivite extends JPanel {

        // Activité affichée
        private final Activite activite;

        // Constructeur
        PhotoActivite(Activite activite) {
            // Mémorise activite dans l'attribut activite
            this.activite = activite;
            // Transparent : on voit le fond de ce qui est derrière
            setOpaque(false);
            // Hauteur fixe de la photo
            setPreferredSize(new Dimension(260, 150));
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
            // Dimension actuelle du composant
            int l = getWidth();
            // Dimension actuelle du composant
            int h = getHeight();
            // Mémorise la zone de dessin d'origine
            java.awt.Shape zoneOrigine = g2.getClip();
            // clip() RESTREINT la zone (intersection) ; setClip() la remplacerait et la photo déborderait sur le texte.
            // Rectangle arrondi plus haut que la zone -> seuls les coins du HAUT sont arrondis
            g2.clip(new RoundRectangle2D.Float(1, 1, l - 2, h + 20, 16, 16));
            // Photo en mode couverture (remplit sans déformer)
            Images.dessinerCouverture(g2, Images.image(activite.getImage()), 0, 0, l, h);
            // Restaure la zone d'origine pour dessiner le badge
            g2.setClip(zoneOrigine);
            // Badge du type en haut à gauche : fond noir semi-transparent
            String texte = activite.getType().toUpperCase();
            // Police de g2
            g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
            // Largeur du badge = largeur du texte + marges
            int largeur = g2.getFontMetrics().stringWidth(texte) + 20;
            // Couleur du pinceau pour la forme suivante
            g2.setColor(new Color(0, 0, 0, 150));
            // Rectangle arrondi plein
            g2.fillRoundRect(12, 12, largeur, 24, 24, 24);
            // Couleur du pinceau pour la forme suivante
            g2.setColor(Color.WHITE);
            // Ecrit le texte à la position (x, y de la ligne de base)
            g2.drawString(texte, 22, 28);
            // Libère la copie du pinceau
            g2.dispose();
        }
    }

    /**
     * Panneau qui implémente Scrollable : il prend TOUJOURS la largeur de la zone visible,
     * ainsi la grille de 3 colonnes s'adapte à la fenêtre et seule la barre verticale apparaît.
     */
    private static class GrilleDefilante extends JPanel implements Scrollable {

        // Taille de la zone visible souhaitée = taille préférée
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            // La taille préférée du panneau
            return getPreferredSize();
        }

        // Défilement de 18 px par cran de molette
        @Override
        public int getScrollableUnitIncrement(Rectangle zone, int orientation, int direction) {
            // 18 pixels par cran de molette
            return 18;
        }

        // Défilement d'une page entière (clic dans la barre)
        @Override
        public int getScrollableBlockIncrement(Rectangle zone, int orientation, int direction) {
            // Une hauteur (ou largeur) de zone visible
            return orientation == SwingConstants.VERTICAL ? zone.height : zone.width;
        }

        // Toujours la largeur visible : pas de barre horizontale
        @Override
        public boolean getScrollableTracksViewportWidth() {
            // Renvoie true
            return true;
        }

        // La hauteur, elle, peut dépasser : barre verticale
        @Override
        public boolean getScrollableTracksViewportHeight() {
            // Renvoie false
            return false;
        }
    }
}