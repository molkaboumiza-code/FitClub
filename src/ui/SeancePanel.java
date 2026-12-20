package ui;

// AWT
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
// Swing
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import dao.AdherentDAO;
import dao.PresenceDAO;
import dao.SeanceDAO;
import model.Adherent;
import model.Presence;
import model.Seance;
import util.RegleMetierException;
import util.Validateur;

/**
 * Page « Séances » : planning à gauche, inscrits de la séance sélectionnée à droite.
 * JSplitPane (composant intermédiaire du cours) sépare les deux zones.
 */
public class SeancePanel extends JPanel implements Rafraichissable, ActionListener {

    // Format court de la date dans le planning : 16/12 (suivi de l'heure : 16/12  18:00)
    private static final java.time.format.DateTimeFormatter FORMAT_COURT = java.time.format.DateTimeFormatter.ofPattern("dd/MM");

    // DAO
    private final SeanceDAO seanceDAO = new SeanceDAO();
    // Accès aux données : PresenceDAO
    private final PresenceDAO presenceDAO = new PresenceDAO();

    // ---- Planning ----
    private final ModeleTable<Seance> modeleSeances = new ModeleTable<>(
            new String[]{"Quand", "Activité", "Coach", "Salle", "Places", "État"},
            s -> new Object[]{s.getDate().format(FORMAT_COURT) + "  " + s.getHeure(), s.getActivite().getNom(),
                    s.getCoach().getNomComplet(), s.getSalle(),
                    s.getNbInscrits() + " / " + s.getActivite().getCapacite(), etatRemplissage(s)});
    // Tableau Swing branché sur le modèle modeleSeances
    private final JTable tableSeances = new JTable(modeleSeances);
    // Liste déroulante cmbPeriode (contient des String)
    private final JComboBox<String> cmbPeriode = new JComboBox<>(new String[]{"À venir", "Aujourd'hui", "Passées", "Toutes"});

    // ---- Inscrits ----
    private final ModeleTable<Presence> modelePresences = new ModeleTable<>(
            new String[]{"Adhérent", "N°", "Statut"},
            p -> new Object[]{p.getAdherent().getNomComplet(), p.getAdherent().getNumero(), statutPresence(p)});
    // Tableau Swing branché sur le modèle modelePresences
    private final JTable tablePresences = new JTable(modelePresences);
    // Libellé lblSeance, mis à jour par le code
    private final JLabel lblSeance = new JLabel("Sélectionne une séance");
    // Libellé lblPlaces, mis à jour par le code
    private final JLabel lblPlaces = new JLabel(" ");
    // Composant barreRemplissage (JProgressBar)
    private final JProgressBar barreRemplissage = new JProgressBar(0, 100);

    // Boutons
    private final BoutonStyle btnPlanifier = new BoutonStyle("Planifier", "ajouter");
    // Bouton « Modifier »
    private final BoutonStyle btnModifier = new BoutonStyle("Modifier", "modifier", BoutonStyle.Variante.SECONDAIRE);
    // Bouton « Supprimer »
    private final BoutonStyle btnSupprimer = new BoutonStyle("Supprimer", "supprimer", BoutonStyle.Variante.DANGER);
    // Bouton « Inscrire »
    private final BoutonStyle btnInscrire = new BoutonStyle("Inscrire", "ajouter");
    // Bouton « Pointer »
    private final BoutonStyle btnPointer = new BoutonStyle("Pointer", "valider", BoutonStyle.Variante.SECONDAIRE);
    // Bouton « Retirer »
    private final BoutonStyle btnDesinscrire = new BoutonStyle("Retirer", "supprimer", BoutonStyle.Variante.SECONDAIRE);

    // Constructeur
    public SeancePanel() {
        // Constructeur de la classe mère : panneau en BorderLayout
        super(new BorderLayout());
        // Transparent : on voit le fond de ce qui est derrière
        setOpaque(false);
        // En-tête de page (titre, sous-titre, boutons) placé en haut
        add(Theme.creerEntete("Séances & présences", "Planifie les cours, inscris les adhérents et pointe les présences.",
                btnSupprimer, btnModifier, btnPlanifier), BorderLayout.NORTH);

        // ===== Carte de gauche : planning =====
        CartePanel gauche = new CartePanel(new BorderLayout(0, 12));
        // Panneau barreGauche en FlowLayout
        JPanel barreGauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        // Transparent : on voit le fond de ce qui est derrière
        barreGauche.setOpaque(false);
        // Libellé
        JLabel lblPeriode = new JLabel("Période :");
        // Couleur du texte de lblPeriode
        lblPeriode.setForeground(Theme.TEXTE_SECONDAIRE);
        // Ajoute lblPeriode dans barreGauche
        barreGauche.add(lblPeriode);
        // Ajoute cmbPeriode dans barreGauche
        barreGauche.add(cmbPeriode);
        // Place barreGauche en haut (NORTH)
        gauche.add(barreGauche, BorderLayout.NORTH);
        // Tableau tableSeances avec barres de défilement, au centre de gauche
        gauche.add(Theme.creerScroll(tableSeances), BorderLayout.CENTER);
        // Applique le style de la charte à tableSeances
        Theme.styliserTable(tableSeances);
        // Largeurs relatives des colonnes de tableSeances
        Theme.largeursColonnes(tableSeances, 110, 120, 120, 95, 65, 115);
        // Applique le style de la charte à cmbPeriode
        Theme.styliserCombo(cmbPeriode);

        // ===== Carte de droite : inscrits =====
        CartePanel droite = new CartePanel(new BorderLayout(0, 12));
        // En-tête : nom de la séance, places, barre de remplissage
        JPanel infos = new JPanel(new GridLayout(3, 1, 0, 6));
        // Transparent : on voit le fond de ce qui est derrière
        infos.setOpaque(false);
        // Police de lblSeance
        lblSeance.setFont(new Font("Segoe UI", Font.BOLD, 15));
        // Couleur du texte de lblSeance
        lblSeance.setForeground(Theme.TEXTE);
        // Couleur du texte de lblPlaces
        lblPlaces.setForeground(Theme.TEXTE_SECONDAIRE);
        // Couleur du texte de barreRemplissage
        barreRemplissage.setForeground(Theme.ACCENT);
        // Couleur de fond
        barreRemplissage.setBackground(Theme.FOND);
        // Pas de bordure Swing
        barreRemplissage.setBorderPainted(false);
        // Taille souhaitée de barreRemplissage
        barreRemplissage.setPreferredSize(new Dimension(100, 8));
        // Ajoute lblSeance dans infos
        infos.add(lblSeance);
        // Ajoute lblPlaces dans infos
        infos.add(lblPlaces);
        // Ajoute barreRemplissage dans infos
        infos.add(barreRemplissage);
        // Boutons des inscriptions : GridLayout 1 ligne x 3 colonnes, même largeur pour les trois
        JPanel boutonsDroite = new JPanel(new GridLayout(1, 3, 8, 0));
        // Transparent : on voit le fond de ce qui est derrière
        boutonsDroite.setOpaque(false);
        // Ajoute btnInscrire dans boutonsDroite
        boutonsDroite.add(btnInscrire);
        // Ajoute btnPointer dans boutonsDroite
        boutonsDroite.add(btnPointer);
        // Ajoute btnDesinscrire dans boutonsDroite
        boutonsDroite.add(btnDesinscrire);
        // Place infos en haut (NORTH)
        droite.add(infos, BorderLayout.NORTH);
        // Tableau tablePresences avec barres de défilement, au centre de droite
        droite.add(Theme.creerScroll(tablePresences), BorderLayout.CENTER);
        // Place boutonsDroite en bas (SOUTH)
        droite.add(boutonsDroite, BorderLayout.SOUTH);
        // Applique le style de la charte à tablePresences
        Theme.styliserTable(tablePresences);

        // ===== JSplitPane horizontal : planning | inscrits =====
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, gauche, droite);
        // 62 % de l'espace supplémentaire va à gauche
        split.setResizeWeight(0.62);
        // Largeur du séparateur
        split.setDividerSize(18);
        // Bordure
        split.setBorder(null);
        // Transparent : on voit le fond de ce qui est derrière
        split.setOpaque(false);
        // Redessin continu pendant le déplacement du séparateur
        split.setContinuousLayout(true);
        // Position de départ du séparateur en pixels (déplaçable ensuite à la souris)
        split.setDividerLocation(610);
        // Place split au centre (CENTER)
        add(split, BorderLayout.CENTER);

        // ===== Evénements =====
        btnPlanifier.addActionListener(this);
        // Le clic sur btnModifier sera traité par actionPerformed de cette classe
        btnModifier.addActionListener(this);
        // Le clic sur btnSupprimer sera traité par actionPerformed de cette classe
        btnSupprimer.addActionListener(this);
        // Le clic sur btnInscrire sera traité par actionPerformed de cette classe
        btnInscrire.addActionListener(this);
        // Le clic sur btnPointer sera traité par actionPerformed de cette classe
        btnPointer.addActionListener(this);
        // Le clic sur btnDesinscrire sera traité par actionPerformed de cette classe
        btnDesinscrire.addActionListener(this);
        // Lambda : au clic / changement de cmbPeriode, exécute rafraichir()
        cmbPeriode.addActionListener(e -> rafraichir());
        // ListSelectionListener : quand la sélection du planning change, on charge les inscrits
        tableSeances.getSelectionModel().addListSelectionListener(e -> {
            // getValueIsAdjusting : on attend la fin du clic pour ne charger qu'une fois
            if (!e.getValueIsAdjusting()) {
                // Recharge les données affichées
                chargerInscrits();
            }
        });
    }

    // ======================= CHARGEMENT =======================

    // Recharge le planning (en gardant la séance sélectionnée si possible)
    @Override
    public void rafraichir() {
        // Séance sélectionnée avant le rechargement
        Seance avant = seanceSelectionnee();
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Affiche les nouvelles lignes dans le tableau (modeleSeances)
            modeleSeances.setLignes(seanceDAO.trouverParPeriode((String) cmbPeriode.getSelectedItem()));
            // Re-sélectionne la même séance (par id) après rechargement
            if (avant != null) {
                // Parcourt les lignes rechargées
                for (int i = 0; i < modeleSeances.getRowCount(); i++) {
                    // Même séance qu'avant
                    if (modeleSeances.getLigne(i).getId() == avant.getId()) {
                        // Re-sélectionne cette ligne
                        tableSeances.setRowSelectionInterval(i, i);
                    }
                }
            }
            // Recharge les données affichées
            chargerInscrits();
        } catch (SQLException e) {
            // Affiche l'erreur de base de données et l'écrit dans le journal
            Messages.erreurSQL(this, e);
        }
    }

    // Charge les inscrits de la séance sélectionnée
    private void chargerInscrits() {
        // Séance sélectionnée (null si aucune)
        Seance s = seanceSelectionnee();
        // Aucune séance sélectionnée : panneau vide
        if (s == null) {
            // Affiche les nouvelles lignes dans le tableau (modelePresences)
            modelePresences.setLignes(List.of());
            // Met à jour le texte de lblSeance
            lblSeance.setText("Sélectionne une séance");
            // Met à jour le texte de lblPlaces
            lblPlaces.setText("Clique sur une ligne du planning pour voir les inscrits.");
            // Avancement affiché par barreRemplissage
            barreRemplissage.setValue(0);
            // Sortie immédiate de la méthode
            return;
        }
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Affiche les nouvelles lignes dans le tableau (modelePresences)
            modelePresences.setLignes(presenceDAO.trouverParSeance(s.getId()));
            // Met à jour le texte de lblSeance
            lblSeance.setText(s.getActivite().getNom() + "  •  " + Validateur.formater(s.getDate()) + "  " + s.getCreneau());
            // Met à jour le texte de lblPlaces
            lblPlaces.setText(s.getNbInscrits() + " inscrit(s) sur " + s.getActivite().getCapacite() + " places   •   "
                    + s.placesRestantes() + " restante(s)   •   " + s.getNbPresents() + " présent(s)");
            // Avancement affiché par barreRemplissage
            barreRemplissage.setValue(s.tauxRemplissage());
            // Barre rouge si complète
            barreRemplissage.setForeground(s.estComplete() ? Theme.DANGER : Theme.ACCENT);
        } catch (SQLException e) {
            // Affiche l'erreur de base de données et l'écrit dans le journal
            Messages.erreurSQL(this, e);
        }
    }

    // ======================= TEXTES CALCULES =======================

    // Etat de remplissage d'une séance (coloré par Theme.couleurEtat)
    private static String etatRemplissage(Seance s) {
        // Plus aucune place
        if (s.estComplete()) {
            // Texte affiché en rouge
            return "Complète";
        }
        // 80 % ou plus
        return s.tauxRemplissage() >= 80 ? "Presque plein" : "Libre";
    }

    // Statut d'un inscrit : on ne parle de présence/absence que le jour J ou après
    private String statutPresence(Presence p) {
        // Séance sélectionnée (null si aucune)
        Seance s = seanceSelectionnee();
        // Pointé présent
        if (p.isPresent()) {
            // Texte affiché en vert
            return "Présent";
        }
        // Séance aujourd'hui ou future : pas encore pointé
        if (s != null && !s.getDate().isBefore(LocalDate.now())) {
            // Pas encore pointé
            return "Inscrit";
        }
        // Séance passée et pas pointé
        return "Absent";
    }

    // ======================= SELECTIONS =======================

    // Séance sélectionnée (null si aucune)
    private Seance seanceSelectionnee() {
        // Indice de la ligne sélectionnée (-1 si aucune)
        int ligne = tableSeances.getSelectedRow();
        return ligne < 0 ? null : modeleSeances.getLigne(tableSeances.convertRowIndexToModel(ligne));
    }

    // Inscription sélectionnée (null si aucune)
    private Presence presenceSelectionnee() {
        // Indice de la ligne sélectionnée (-1 si aucune)
        int ligne = tablePresences.getSelectedRow();
        return ligne < 0 ? null : modelePresences.getLigne(tablePresences.convertRowIndexToModel(ligne));
    }

    // ======================= ACTIONS =======================

    // Inscription : JOptionPane avec une liste déroulante comme contenu
    private void inscrire(Seance s) throws SQLException, RegleMetierException {
        // Liste des adhérents actifs
        JComboBox<Adherent> cmb = new JComboBox<>();
        // Boucle foreach sur la liste renvoyée par AdherentDAO.trouverActifs()
        for (Adherent a : new AdherentDAO().trouverActifs()) {
            // Ajoute un élément à la liste cmb
            cmb.addItem(a);
        }
        // Applique le style de la charte à cmb
        Theme.styliserCombo(cmb);
        // showConfirmDialog accepte un composant à la place du texte
        int choix = JOptionPane.showConfirmDialog(this, new Object[]{"Adhérent à inscrire à " + s + " :", cmb},
                "Inscription", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        // OK cliqué et un adhérent choisi
        if (choix == JOptionPane.OK_OPTION && cmb.getSelectedItem() != null) {
            // Transaction avec toutes les règles (capacité, abonnement, doublon...)
            presenceDAO.inscrire(s.getId(), (Adherent) cmb.getSelectedItem());
            // Recharge les données affichées
            rafraichir();
        }
    }

    // Aiguillage des 6 boutons ; les exceptions sont traitées en un seul endroit
    @Override
    public void actionPerformed(ActionEvent e) {
        // Composant qui a déclenché l'événement
        Object source = e.getSource();
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            if (source == btnPlanifier) {
                // Formulaire de planification ; true si enregistré
                if (new SeanceDialog(SwingUtilities.getWindowAncestor(this), null).afficher()) {
                    // Recharge les données affichées
                    rafraichir();
                }
                // Sortie immédiate de la méthode
                return;
            }
            // Toutes les autres actions demandent une séance sélectionnée
            Seance s = seanceSelectionnee();
            if (s == null) {
                // Affiche un avertissement à l'utilisateur
                Messages.avertissement(this, "Sélectionne d'abord une séance dans le planning.");
                // Sortie immédiate de la méthode
                return;
            }
            if (source == btnModifier) {
                // Formulaire pré-rempli ; true si enregistré
                if (new SeanceDialog(SwingUtilities.getWindowAncestor(this), s).afficher()) {
                    // Recharge les données affichées
                    rafraichir();
                }
            } else if (source == btnSupprimer) {
                // Confirmation avant suppression
                if (Messages.confirmer(this, "Supprimer la séance " + s + " du " + Validateur.formater(s.getDate())
                        + " ?\nSes " + s.getNbInscrits() + " inscription(s) seront aussi supprimées.")) {
                    // Suppression (inscriptions en cascade)
                    seanceDAO.supprimer(s.getId());
                    // Recharge les données affichées
                    rafraichir();
                }
            } else if (source == btnInscrire) {
                // Appelle la méthode correspondante de cette classe
                inscrire(s);
            } else {
                // Pointer / retirer : il faut aussi un inscrit sélectionné
                Presence p = presenceSelectionnee();
                if (p == null) {
                    // Affiche un avertissement à l'utilisateur
                    Messages.avertissement(this, "Sélectionne d'abord un inscrit dans la liste de droite.");
                    // Sortie immédiate de la méthode
                    return;
                }
                if (source == btnPointer) {
                    // Inverse l'état présent / absent
                    presenceDAO.definirPresence(p.getId(), !p.isPresent(), s.getDate());
                } else if (Messages.confirmer(this, "Retirer " + p.getAdherent().getNomComplet() + " de la séance ?")) {
                    // Suppression de l'inscription
                    presenceDAO.desinscrire(p.getId());
                }
                // Recharge les données affichées
                rafraichir();
            }
        } catch (SQLException ex) {
            // Affiche l'erreur de base de données et l'écrit dans le journal
            Messages.erreurSQL(this, ex);
        } catch (RegleMetierException ex) {
            // Affiche le message de la règle métier non respectée
            Messages.avertissement(this, ex.getMessage());
        }
    }
}