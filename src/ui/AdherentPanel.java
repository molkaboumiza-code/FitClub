package ui;

// AWT
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
// Collections
import java.util.ArrayList;
import java.util.List;
// Swing
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import dao.AdherentDAO;
import model.Adherent;
import util.RegleMetierException;
import util.Validateur;

/**
 * Page « Adhérents » : liste, recherche instantanée, filtre par état, ajout, modification, suppression.
 * Elle implémente :
 *  - Rafraichissable : MainFrame recharge les données quand on ouvre la page ;
 *  - ActionListener : la page gère elle-même les clics sur ses boutons.
 */
public class AdherentPanel extends JPanel implements Rafraichissable, ActionListener {

    // Accès aux données
    private final AdherentDAO dao = new AdherentDAO();
    // Modèle générique : la lambda dit quelles valeurs afficher pour chaque adhérent
    private final ModeleTable<Adherent> modele = new ModeleTable<>(
            new String[]{"N°", "Nom", "Prénom", "Téléphone", "Email", "Inscrit le", "État"},
            a -> new Object[]{a.getNumero(), a.getNom(), a.getPrenom(), a.getTelephone(), a.getEmail(),
                    Validateur.formater(a.getDateInscription()), a.getEtat().getLibelle()});
    // Le tableau Swing branché sur le modèle
    private final JTable table = new JTable(modele);
    // Zone de recherche
    private final JTextField txtRecherche = Theme.creerChamp(24);
    // Filtre par état
    private final JComboBox<String> cmbEtat = new JComboBox<>(new String[]{"Tous les états", "Actif", "Suspendu", "Inactif"});
    // Nombre de résultats affichés
    private final JLabel lblCompteur = new JLabel();
    // Boutons d'action
    private final BoutonStyle btnAjouter = new BoutonStyle("Nouvel adhérent", "ajouter");
    // Bouton « Modifier »
    private final BoutonStyle btnModifier = new BoutonStyle("Modifier", "modifier", BoutonStyle.Variante.SECONDAIRE);
    // Bouton « Supprimer »
    private final BoutonStyle btnSupprimer = new BoutonStyle("Supprimer", "supprimer", BoutonStyle.Variante.DANGER);
    // Bouton « Exporter »
    private final BoutonStyle btnExporter = new BoutonStyle("Exporter", "exporter", BoutonStyle.Variante.SECONDAIRE);

    // Constructeur : construction de l'interface
    public AdherentPanel() {
        // BorderLayout : en-tête en haut, carte au centre
        super(new BorderLayout());
        // Transparent : on voit le fond gris de la fenêtre
        setOpaque(false);
        // En-tête de page avec les boutons d'action
        add(Theme.creerEntete("Adhérents", "Gérez les membres du club : coordonnées, état et inscription.",
                btnExporter, btnSupprimer, btnModifier, btnAjouter), BorderLayout.NORTH);

        // Barre de filtres : icône loupe + champ + liste déroulante
        JPanel filtres = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        // Transparent : on voit le fond de ce qui est derrière
        filtres.setOpaque(false);
        // Icône loupe grise devant le champ de recherche
        filtres.add(new JLabel(Images.icone("chercher", Theme.TEXTE_SECONDAIRE)));
        // Ajoute txtRecherche dans filtres
        filtres.add(txtRecherche);
        // Ajoute cmbEtat dans filtres
        filtres.add(cmbEtat);
        // Info-bulle sur le champ de recherche
        txtRecherche.setToolTipText("Rechercher par nom, prénom, numéro ou email");
        // Compteur en gris à droite
        lblCompteur.setForeground(Theme.TEXTE_SECONDAIRE);
        // Ligne du haut de la carte
        JPanel barre = new JPanel(new BorderLayout());
        // Transparent : on voit le fond de ce qui est derrière
        barre.setOpaque(false);
        // Place filtres à gauche (WEST)
        barre.add(filtres, BorderLayout.WEST);
        // Place lblCompteur à droite (EAST)
        barre.add(lblCompteur, BorderLayout.EAST);

        // Carte blanche contenant la barre et le tableau
        CartePanel carte = new CartePanel(new BorderLayout(0, 14));
        // Place barre en haut (NORTH)
        carte.add(barre, BorderLayout.NORTH);
        // Tableau table avec barres de défilement, au centre de carte
        carte.add(Theme.creerScroll(table), BorderLayout.CENTER);
        // Place carte au centre (CENTER)
        add(carte, BorderLayout.CENTER);

        // Style
        Theme.styliserTable(table);
        // Largeurs relatives des colonnes de table
        Theme.largeursColonnes(table, 90, 110, 100, 100, 220, 100, 100);
        // Applique le style de la charte à cmbEtat
        Theme.styliserCombo(cmbEtat);

        // ===== Evénements =====
        // Les 3 boutons sont écoutés par la page elle-même (this implémente ActionListener)
        btnAjouter.addActionListener(this);
        // Le clic sur btnModifier sera traité par actionPerformed de cette classe
        btnModifier.addActionListener(this);
        // Le clic sur btnSupprimer sera traité par actionPerformed de cette classe
        btnSupprimer.addActionListener(this);
        // Le clic sur btnExporter sera traité par actionPerformed de cette classe
        btnExporter.addActionListener(this);
        // Recherche instantanée : on filtre à chaque touche relâchée (KeyListener via KeyAdapter)
        txtRecherche.addKeyListener(new KeyAdapter() {
            // Appelée quand une touche est relâchée dans le champ
            @Override
            public void keyReleased(KeyEvent e) {
                // Relance le filtrage
                filtrer();
            }
        });
        // Changement de filtre : lambda (ActionListener n'a qu'une méthode)
        cmbEtat.addActionListener(e -> filtrer());
        // Double-clic sur une ligne = modifier (MouseListener via MouseAdapter)
        table.addMouseListener(new MouseAdapter() {
            // Appelée à chaque clic sur le tableau
            @Override
            public void mouseClicked(MouseEvent e) {
                // 2 clics sur une ligne sélectionnée
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    // Appelle la méthode correspondante de cette classe
                    modifier();
                }
            }
        });
    }

    // Appelée par MainFrame à l'ouverture de la page
    @Override
    public void rafraichir() {
        // Recharge en tenant compte des filtres actuels
        filtrer();
    }

    // Recherche en base puis filtre par état en Java
    private void filtrer() {
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Recherche SQL (LIKE) sur le texte saisi
            List<Adherent> trouves = dao.rechercher(txtRecherche.getText().trim());
            // Etat choisi dans la liste
            String etat = (String) cmbEtat.getSelectedItem();
            // Liste filtrée
            List<Adherent> resultat = new ArrayList<>();
            // Parcours des adhérents trouvés
            for (Adherent a : trouves) {
                // Index 0 = « Tous les états » ; sinon l'état doit correspondre
                if (cmbEtat.getSelectedIndex() == 0 || a.getEtat().getLibelle().equals(etat)) {
                    // Construit l'objet à partir de la ligne et l'ajoute à la liste
                    resultat.add(a);
                }
            }
            // Affichage dans le tableau
            modele.setLignes(resultat);
            // Mise à jour du compteur
            lblCompteur.setText(resultat.size() + " adhérent(s)");
        } catch (SQLException e) {
            // Erreur de base : message + journal
            Messages.erreurSQL(this, e);
        }
    }

    // Renvoie l'adhérent sélectionné, ou null (avec un message) si aucune ligne n'est sélectionnée
    private Adherent selection() {
        // Index de la ligne sélectionnée (-1 si aucune)
        int ligne = table.getSelectedRow();
        // Aucune sélection
        if (ligne < 0) {
            // Affiche un avertissement à l'utilisateur
            Messages.avertissement(this, "Sélectionne d'abord un adhérent dans la liste.");
            // Renvoie null (rien à renvoyer)
            return null;
        }
        // Objet correspondant dans le modèle
        return modele.getLigne(table.convertRowIndexToModel(ligne));
    }

    // Ouvre le formulaire de création
    private void ajouter() {
        // getWindowAncestor : la fenêtre qui contient ce panneau (parent de la boîte)
        AdherentDialog dialogue = new AdherentDialog(SwingUtilities.getWindowAncestor(this), null);
        // afficher() bloque jusqu'à la fermeture ; true si enregistré
        if (dialogue.afficher()) {
            // Recharge la liste
            filtrer();
            // Confirmation
            Messages.info(this, "Adhérent ajouté avec succès.");
        }
    }

    // Ouvre le formulaire de modification
    private void modifier() {
        // Adhérent sélectionné
        Adherent a = selection();
        // Rien de sélectionné : on s'arrête
        if (a == null) {
            // Sortie immédiate de la méthode
            return;
        }
        // Formulaire pré-rempli
        if (new AdherentDialog(SwingUtilities.getWindowAncestor(this), a).afficher()) {
            // Recharge les données affichées
            filtrer();
        }
    }

    // Supprime après confirmation
    private void supprimer() {
        // Adhérent sélectionné
        Adherent a = selection();
        // a absent (null)
        if (a == null) {
            // Sortie immédiate de la méthode
            return;
        }
        // Demande de confirmation (JOptionPane.showConfirmDialog)
        if (!Messages.confirmer(this, "Supprimer " + a.getNomComplet() + " ?\n"
                + "Ses abonnements et ses inscriptions aux séances seront aussi supprimés.")) {
            // Sortie immédiate de la méthode
            return;
        }
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Suppression en base
            dao.supprimer(a.getId());
            // Recharge
            filtrer();
        } catch (SQLException e) {
            // Erreur technique
            Messages.erreurSQL(this, e);
        } catch (RegleMetierException e) {
            // Règle métier
            Messages.avertissement(this, e.getMessage());
        }
    }

    // Aiguillage des clics selon le bouton source
    @Override
    public void actionPerformed(ActionEvent e) {
        // getSource() renvoie le composant qui a déclenché l'événement
        Object source = e.getSource();
        // Clic sur btnAjouter
        if (source == btnAjouter) {
            // Appelle la méthode correspondante de cette classe
            ajouter();
        } else if (source == btnModifier) {
            // Appelle la méthode correspondante de cette classe
            modifier();
        } else if (source == btnSupprimer) {
            // Appelle la méthode correspondante de cette classe
            supprimer();
        } else if (source == btnExporter) {
            // Exporte les lignes AFFICHEES (donc filtrées) avec le même type de lambda que le tableau
            ExportUI.exporter(this, "fitclub-adherents.csv",
                    new String[]{"Numéro", "Nom", "Prénom", "Téléphone", "Email", "Inscription", "État"},
                    modele.getLignes(),
                    a -> new Object[]{a.getNumero(), a.getNom(), a.getPrenom(), a.getTelephone(), a.getEmail(),
                            Validateur.formater(a.getDateInscription()), a.getEtat().getLibelle()});
        }
    }
}