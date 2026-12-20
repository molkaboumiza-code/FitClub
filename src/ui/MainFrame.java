package ui;

// AWT
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
// Dates (barre d'état)
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
// Collections
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
// Swing
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import util.Journal;
import util.PreferencesApp;

/**
 * Fenêtre principale : barre latérale de navigation à gauche, pages au centre (CardLayout),
 * barre de menus en haut, barre d'état en bas.
 */
public class MainFrame extends JFrame implements ActionListener {

    // CardLayout : une seule page visible à la fois, comme un paquet de cartes (Chapitre 4)
    private final CardLayout cartes = new CardLayout();
    // Conteneur des pages
    private final JPanel contenu = new JPanel(cartes);
    // Zone de la barre latérale qui reçoit les boutons de navigation
    private final JPanel zoneNavigation = new JPanel();
    // Menu « Navigation » rempli au fur et à mesure des pages
    private final JMenu menuNavigation = new JMenu("Navigation");
    // Pages dans l'ordre d'ajout (LinkedHashMap garde l'ordre d'insertion, Chapitre 2)
    private final Map<String, JPanel> pages = new LinkedHashMap<>();
    // Boutons de navigation par clé de page
    private final Map<String, BoutonNavigation> boutons = new HashMap<>();
    // Texte de la barre d'état
    private final JLabel lblStatut = new JLabel();
    // Clé de la page affichée
    private String pageCourante;

    // Constructeur : construit toute la fenêtre
    public MainFrame() {
        // Titre de la fenêtre
        super("FitClub – Gestion de salle de sport");
        // La croix ne ferme pas directement : on passe par quitter() pour demander confirmation
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        // Ecouteur de fenêtre (classe anonyme qui hérite de WindowAdapter)
        addWindowListener(new WindowAdapter() {
            // Appelée quand on clique sur la croix
            @Override
            public void windowClosing(WindowEvent e) {
                // Confirmation puis fermeture
                quitter();
            }
        });
        // Icône de la fenêtre (barre des tâches)
        BufferedImage logo = Images.image("logo");
        // Seulement si logo existe
        if (logo != null) {
            // Icône de la fenêtre et de la barre des tâches
            setIconImage(logo);
        }
        // Taille minimale
        setMinimumSize(new Dimension(1200, 740));

        // Zone des pages : fond gris + marges
        contenu.setBackground(Theme.FOND);
        // Marges intérieures (haut, gauche, bas, droite)
        contenu.setBorder(BorderFactory.createEmptyBorder(26, 30, 26, 30));

        // Assemblage général en BorderLayout
        JPanel racine = new JPanel(new BorderLayout());
        // Place construireMenuLateral() à gauche (WEST)
        racine.add(construireMenuLateral(), BorderLayout.WEST);
        // Place contenu au centre (CENTER)
        racine.add(contenu, BorderLayout.CENTER);
        // Place construireBarreEtat() en bas (SOUTH)
        racine.add(construireBarreEtat(), BorderLayout.SOUTH);
        // Ce panneau devient le contenu de la fenêtre
        setContentPane(racine);
        // Barre de menus
        setJMenuBar(construireBarreMenus());

        // ===== Pages de l'application (une ligne par page, ajoutées sprint après sprint) =====
        ajouterPage("dashboard", "Tableau de bord", "dashboard", new DashboardPanel());
        // Page « Adhérents » : carte du CardLayout + bouton latéral + menu
        ajouterPage("adherents", "Adhérents", "adherents", new AdherentPanel());
        // Page « Abonnements » : carte du CardLayout + bouton latéral + menu
        ajouterPage("abonnements", "Abonnements", "abonnements", new AbonnementPanel());
        // Page « Activités » : carte du CardLayout + bouton latéral + menu
        ajouterPage("activites", "Activités", "activites", new ActivitePanel());
        // Page « Coachs » : carte du CardLayout + bouton latéral + menu
        ajouterPage("coachs", "Coachs", "coachs", new CoachPanel());
        // Page « Séances » : carte du CardLayout + bouton latéral + menu
        ajouterPage("seances", "Séances", "seances", new SeancePanel());
        // Page « Statistiques » : carte du CardLayout + bouton latéral + menu
        ajouterPage("stats", "Statistiques", "stats", new StatsPanel());

        // Préférences sérialisées de la dernière session (taille de fenêtre, dernière page)
        PreferencesApp prefs = PreferencesApp.get();
        // Taille mémorisée et centrage à l'écran
        setSize(prefs.getLargeur(), prefs.getHauteur());
        // Centre la fenêtre sur l'écran
        setLocationRelativeTo(null);
        // Fenêtre agrandie si elle l'était à la fermeture
        if (prefs.isMaximisee()) {
            // Fenêtre agrandie
            setExtendedState(JFrame.MAXIMIZED_BOTH);
        }
        // Rouvre la dernière page consultée (ou la première si elle n'existe plus)
        afficherPage(pages.containsKey(prefs.getDernierePage()) ? prefs.getDernierePage() : pages.keySet().iterator().next());
    }

    // ======================= NAVIGATION =======================

    // Enregistre une page : carte du CardLayout + bouton latéral + entrée de menu avec raccourci
    private void ajouterPage(String cle, String libelle, String icone, JPanel page) {
        // Mémorise la page
        pages.put(cle, page);
        // Ajoute la page au CardLayout sous le nom « cle »
        contenu.add(page, cle);
        // Bouton de la barre latérale
        BoutonNavigation bouton = new BoutonNavigation(libelle, icone);
        // Clic sur le bouton : lambda qui affiche la page
        bouton.addActionListener(e -> afficherPage(cle));
        // Mémorise le bouton
        boutons.put(cle, bouton);
        // Ajout dans la barre latérale + petit espace
        zoneNavigation.add(bouton);
        // Espace vertical (Glue = espace extensible qui pousse vers le bas)
        zoneNavigation.add(Box.createVerticalStrut(4));
        // Entrée dans le menu Navigation, avec le raccourci Ctrl+1, Ctrl+2...
        JMenuItem item = new JMenuItem(libelle);
        // Raccourci clavier de l'élément de menu
        item.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_0 + pages.size(), InputEvent.CTRL_DOWN_MASK));
        // Lambda : au clic / changement de item, exécute afficherPage(cle)
        item.addActionListener(e -> afficherPage(cle));
        // Ajoute item dans menuNavigation
        menuNavigation.add(item);
    }

    // Affiche la page demandée
    public void afficherPage(String cle) {
        // Montre la carte correspondante
        cartes.show(contenu, cle);
        // Met en surbrillance le bon bouton (parcours de la Map avec entrySet)
        for (Map.Entry<String, BoutonNavigation> entree : boutons.entrySet()) {
            // Sélectionné seulement si c'est le bouton de la page affichée
            entree.getValue().setSelectionne(entree.getKey().equals(cle));
        }
        // Mémorise la page courante
        pageCourante = cle;
        // Récupère la page
        JPanel page = pages.get(cle);
        // Si elle sait se rafraîchir, on recharge ses données (POLYMORPHISME via l'interface)
        if (page instanceof Rafraichissable) {
            // Cast vers l'interface puis appel polymorphe
            ((Rafraichissable) page).rafraichir();
        }
        // Met à jour la barre d'état
        lblStatut.setText("●  Connecté à MySQL – base fitclub     |     Page : " + boutons.get(cle).getText().trim());
    }

    // ======================= CONSTRUCTION DE L'INTERFACE =======================

    // Barre latérale sombre : logo, boutons de navigation, pied de page
    private JPanel construireMenuLateral() {
        // Panneau vertical (BoxLayout Y_AXIS)
        JPanel lateral = new JPanel();
        // BoxLayout vertical : les composants s'empilent de haut en bas
        lateral.setLayout(new BoxLayout(lateral, BoxLayout.Y_AXIS));
        // Couleur de fond
        lateral.setBackground(Theme.SIDEBAR);
        // Taille souhaitée de lateral
        lateral.setPreferredSize(new Dimension(240, 0));
        // Marges intérieures (haut, gauche, bas, droite)
        lateral.setBorder(BorderFactory.createEmptyBorder(24, 14, 18, 14));

        // Bloc logo : image 42 px + nom de l'application
        JLabel lblLogo = new JLabel("FitClub");
        // Image du logo
        BufferedImage logo = Images.image("logo");
        // Redimensionne le logo si l'image existe
        if (logo != null) {
            // Logo réduit à 42 x 42 px
            lblLogo.setIcon(new ImageIcon(logo.getScaledInstance(42, 42, Image.SCALE_SMOOTH)));
        }
        // Espace entre le logo et le texte
        lblLogo.setIconTextGap(12);
        // Police de lblLogo
        lblLogo.setFont(new Font("Segoe UI", Font.BOLD, 22));
        // Couleur du texte de lblLogo
        lblLogo.setForeground(Color.WHITE);
        // Alignement à gauche dans le BoxLayout
        lblLogo.setAlignmentX(Component.LEFT_ALIGNMENT);
        // Slogan sous le logo
        JLabel lblSlogan = new JLabel("Gestion de salle de sport");
        // Police de lblSlogan
        lblSlogan.setFont(Theme.PETIT);
        // Couleur du texte de lblSlogan
        lblSlogan.setForeground(new Color(120, 126, 138));
        // Marges intérieures (haut, gauche, bas, droite)
        lblSlogan.setBorder(BorderFactory.createEmptyBorder(4, 54, 0, 0));
        // Alignement à gauche dans le BoxLayout
        lblSlogan.setAlignmentX(Component.LEFT_ALIGNMENT);
        // Titre de section « MENU »
        JLabel lblMenu = new JLabel("MENU");
        // Police de lblMenu
        lblMenu.setFont(new Font("Segoe UI", Font.BOLD, 11));
        // Couleur du texte de lblMenu
        lblMenu.setForeground(new Color(90, 96, 108));
        // Marges intérieures (haut, gauche, bas, droite)
        lblMenu.setBorder(BorderFactory.createEmptyBorder(30, 10, 10, 0));
        // Alignement à gauche dans le BoxLayout
        lblMenu.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Zone des boutons de navigation
        zoneNavigation.setLayout(new BoxLayout(zoneNavigation, BoxLayout.Y_AXIS));
        // Transparent : on voit le fond de ce qui est derrière
        zoneNavigation.setOpaque(false);
        // Alignement à gauche dans le BoxLayout
        zoneNavigation.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Pied : version
        JLabel lblVersion = new JLabel("FitClub v1.0  •  POO Java 2");
        // Police de lblVersion
        lblVersion.setFont(Theme.PETIT);
        // Couleur du texte de lblVersion
        lblVersion.setForeground(new Color(90, 96, 108));
        // Alignement à gauche dans le BoxLayout
        lblVersion.setAlignmentX(Component.LEFT_ALIGNMENT);
        // Marges intérieures (haut, gauche, bas, droite)
        lblVersion.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));

        // Empilement des éléments ; la « glue » pousse la version tout en bas
        lateral.add(lblLogo);
        // Ajoute lblSlogan dans lateral
        lateral.add(lblSlogan);
        // Ajoute lblMenu dans lateral
        lateral.add(lblMenu);
        // Ajoute zoneNavigation dans lateral
        lateral.add(zoneNavigation);
        // Espace vertical (Glue = espace extensible qui pousse vers le bas)
        lateral.add(Box.createVerticalGlue());
        // Ajoute lblVersion dans lateral
        lateral.add(lblVersion);
        // Renvoie la barre latérale
        return lateral;
    }

    // Barre de menus : Fichier, Navigation, Aide (mnémoniques + raccourcis, comme dans le cours)
    private JMenuBar construireBarreMenus() {
        // La barre
        JMenuBar barre = new JMenuBar();

        // ---- Menu Fichier (Alt+F) ----
        JMenu mFichier = new JMenu("Fichier");
        // Mnémonique : Alt+F ouvre ce menu
        mFichier.setMnemonic('F');
        // Actualiser (F5) : écouteur en CLASSE ANONYME
        JMenuItem miActualiser = new JMenuItem("Actualiser la page");
        // Raccourci clavier de l'élément de menu
        miActualiser.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0));
        // Icône recolorée
        miActualiser.setIcon(Images.icone("actualiser", Theme.TEXTE));
        // Ecouteur en CLASSE ANONYME
        miActualiser.addActionListener(new ActionListener() {
            // Méthode de l'interface ActionListener
            @Override
            public void actionPerformed(ActionEvent e) {
                // Réaffiche (donc recharge) la page courante
                afficherPage(pageCourante);
            }
        });
        // Ajoute miActualiser dans mFichier
        mFichier.add(miActualiser);
        // Séparateur
        mFichier.addSeparator();
        // Quitter (Ctrl+Q) : écouté par la fenêtre elle-même (this)
        JMenuItem miQuitter = new JMenuItem("Quitter");
        // Raccourci clavier de l'élément de menu
        miQuitter.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
        // Le clic sur miQuitter sera traité par actionPerformed de cette classe
        miQuitter.addActionListener(this);
        // Ajoute miQuitter dans mFichier
        mFichier.add(miQuitter);

        // ---- Menu Navigation (Alt+N), rempli par ajouterPage() ----
        menuNavigation.setMnemonic('N');

        // ---- Menu Aide (Alt+A) ----
        JMenu mAide = new JMenu("Aide");
        // Mnémonique : Alt+A ouvre ce menu
        mAide.setMnemonic('A');
        // Elément « À propos »
        JMenuItem miApropos = new JMenuItem("À propos");
        // Le clic sur miApropos sera traité par actionPerformed de cette classe
        miApropos.addActionListener(this);
        // Ajoute miApropos dans mAide
        mAide.add(miApropos);

        // Ajout des menus à la barre
        barre.add(mFichier);
        // Ajoute menuNavigation dans barre
        barre.add(menuNavigation);
        // Ajoute mAide dans barre
        barre.add(mAide);
        // Renvoie la barre
        return barre;
    }

    // Barre d'état en bas de la fenêtre
    private JPanel construireBarreEtat() {
        // Panneau en BorderLayout
        JPanel barre = new JPanel(new BorderLayout());
        // Couleur de fond
        barre.setBackground(Color.WHITE);
        // Trait gris en haut + marges
        barre.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDURE),
                BorderFactory.createEmptyBorder(6, 16, 6, 16)));
        // Statut en vert à gauche
        lblStatut.setFont(Theme.PETIT);
        // Couleur du texte de lblStatut
        lblStatut.setForeground(Theme.SUCCES);
        // Date du jour en toutes lettres, en français, à droite
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH));
        // Libellé
        JLabel lblDate = new JLabel(date);
        // Police de lblDate
        lblDate.setFont(Theme.PETIT);
        // Couleur du texte de lblDate
        lblDate.setForeground(Theme.TEXTE_SECONDAIRE);
        // Assemblage
        barre.add(lblStatut, BorderLayout.WEST);
        // Place lblDate à droite (EAST)
        barre.add(lblDate, BorderLayout.EAST);
        // Renvoie la barre
        return barre;
    }

    // ======================= EVENEMENTS =======================

    // Clics sur « Quitter » et « À propos » : aiguillage par le texte de la commande (comme dans le cours)
    @Override
    public void actionPerformed(ActionEvent e) {
        // Texte de l'élément de menu cliqué
        String commande = e.getActionCommand();
        // Elément « Quitter »
        if (commande.equals("Quitter")) {
            // Appelle la méthode correspondante de cette classe
            quitter();
        } else if (commande.equals("À propos")) {
            // Boîte d'information avec le logo
            BufferedImage logo = Images.image("logo");
            // Message d'information avec le logo comme icône
            javax.swing.JOptionPane.showMessageDialog(this,
                    "FitClub v1.0\nApplication de gestion d'une salle de sport\n\n"
                            + "Java Swing • MySQL • JDBC\nPOO Java 2 – Polytechnique Sousse 2026-2027",
                    "À propos", javax.swing.JOptionPane.INFORMATION_MESSAGE,
                    logo == null ? null : new ImageIcon(logo.getScaledInstance(64, 64, Image.SCALE_SMOOTH)));
        }
    }

    // Ferme l'application après confirmation
    private void quitter() {
        // Question Oui / Non
        if (Messages.confirmer(this, "Voulez-vous vraiment quitter FitClub ?")) {
            // Sauvegarde des préférences (sérialisation de l'objet PreferencesApp)
            PreferencesApp prefs = PreferencesApp.get();
            // Mémorise la page affichée
            prefs.setDernierePage(pageCourante);
            // Taille actuelle et état agrandi (test du bit MAXIMIZED_BOTH)
            prefs.setFenetre(getWidth(), getHeight(), (getExtendedState() & JFrame.MAXIMIZED_BOTH) != 0);
            // Sérialisation dans fitclub.prefs
            prefs.sauvegarder();
            // Trace dans le journal
            Journal.info("Fermeture de l'application");
            // Libère la fenêtre
            dispose();
            // Termine le programme
            System.exit(0);
        }
    }

    /**
     * Bouton de la barre latérale : fond arrondi au survol, barre orange à gauche quand il est sélectionné.
     * Classe interne statique, utilisée seulement par MainFrame.
     */
    static class BoutonNavigation extends JButton implements MouseListener {

        // Icône grise (repos) et blanche (sélection / survol)
        private final ImageIcon iconeGrise;
        // Icône blanche (sélection / survol)
        private final ImageIcon iconeBlanche;
        // Etats visuels
        private boolean selectionne = false;
        // Vrai quand la souris est au-dessus du bouton
        private boolean survol = false;

        // Constructeur
        BoutonNavigation(String texte, String icone) {
            // Texte précédé d'espaces pour décaler du bord
            super("  " + texte);
            // Les deux versions de l'icône
            iconeGrise = Images.icone(icone, new Color(156, 163, 175));
            // Version blanche
            iconeBlanche = Images.icone(icone);
            // Icône grise au départ
            setIcon(iconeGrise);
            // Style : pas de fond Swing, pas de bordure, texte aligné à gauche
            setContentAreaFilled(false);
            // Pas de bordure Swing
            setBorderPainted(false);
            // Pas de cadre pointillé de focus
            setFocusPainted(false);
            // Texte aligné à gauche
            setHorizontalAlignment(SwingConstants.LEFT);
            // Marges intérieures (haut, gauche, bas, droite)
            setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 10));
            // Police normale
            setFont(new Font("Segoe UI", Font.PLAIN, 14));
            // Texte gris clair
            setForeground(new Color(180, 186, 196));
            // Curseur « main » au survol
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            // Largeur maximale : toute la barre ; hauteur fixe 44 px
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            // Alignement à gauche dans le BoxLayout
            setAlignmentX(Component.LEFT_ALIGNMENT);
            // S'écoute lui-même pour le survol
            addMouseListener(this);
        }

        // Change l'état sélectionné et l'apparence
        void setSelectionne(boolean valeur) {
            // Nouvel état
            selectionne = valeur;
            // Texte et icône blancs si sélectionné
            setForeground(valeur ? Color.WHITE : new Color(180, 186, 196));
            // Icône blanche si sélectionné
            setIcon(valeur ? iconeBlanche : iconeGrise);
            // Gras si sélectionné
            setFont(new Font("Segoe UI", valeur ? Font.BOLD : Font.PLAIN, 14));
            // Redessine le composant
            repaint();
        }

        // Dessin du fond
        @Override
        protected void paintComponent(Graphics g) {
            // Copie du pinceau en Graphics2D (plus de fonctions de dessin)
            Graphics2D g2 = (Graphics2D) g.create();
            // Anticrénelage : bords lisses
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            // Fond gris foncé si sélectionné ou survolé
            if (selectionne || survol) {
                // Couleur du pinceau pour la forme suivante
                g2.setColor(Theme.SIDEBAR_SURVOL);
                // Rectangle arrondi plein
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            }
            // Barre orange à gauche si sélectionné
            if (selectionne) {
                // Couleur du pinceau pour la forme suivante
                g2.setColor(Theme.ACCENT);
                // Rectangle arrondi plein
                g2.fillRoundRect(0, 10, 4, getHeight() - 20, 4, 4);
            }
            // Libère la copie du pinceau
            g2.dispose();
            // Texte et icône
            super.paintComponent(g);
        }

        // Survol : entrée
        @Override
        public void mouseEntered(MouseEvent e) {
            // survol passe à true
            survol = true;
            // Icône blanche pendant le survol
            setIcon(iconeBlanche);
            // Redessine le composant
            repaint();
        }

        // Survol : sortie
        @Override
        public void mouseExited(MouseEvent e) {
            // survol passe à false
            survol = false;
            // Revient à l'icône grise sauf si sélectionné
            setIcon(selectionne ? iconeBlanche : iconeGrise);
            // Redessine le composant
            repaint();
        }

        // Méthodes obligatoires de MouseListener non utilisées
        @Override
        public void mouseClicked(MouseEvent e) { }
        @Override
        public void mousePressed(MouseEvent e) { }
        @Override
        public void mouseReleased(MouseEvent e) { }
    }
}