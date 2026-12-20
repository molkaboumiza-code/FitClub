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
import java.util.List;
// Swing
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import dao.CoachDAO;
import model.Coach;
import util.RegleMetierException;

/**
 * Page « Coachs » : liste, recherche par nom ou spécialité, CRUD.
 */
public class CoachPanel extends JPanel implements Rafraichissable, ActionListener {

    // DAO
    private final CoachDAO dao = new CoachDAO();
    // Modèle générique avec une lambda ; getRole() montre le polymorphisme (méthode abstraite de Personne)
    private final ModeleTable<Coach> modele = new ModeleTable<>(
            new String[]{"Matricule", "Nom", "Prénom", "Spécialité", "Téléphone", "Rôle"},
            c -> new Object[]{c.getMatricule(), c.getNom(), c.getPrenom(), c.getSpecialite(), c.getTelephone(), c.getRole()});
    // Tableau
    private final JTable table = new JTable(modele);
    // Recherche
    private final JTextField txtRecherche = Theme.creerChamp(24);
    // Libellé lblCompteur, mis à jour par le code
    private final JLabel lblCompteur = new JLabel();
    // Boutons
    private final BoutonStyle btnAjouter = new BoutonStyle("Nouveau coach", "ajouter");
    // Bouton « Modifier »
    private final BoutonStyle btnModifier = new BoutonStyle("Modifier", "modifier", BoutonStyle.Variante.SECONDAIRE);
    // Bouton « Supprimer »
    private final BoutonStyle btnSupprimer = new BoutonStyle("Supprimer", "supprimer", BoutonStyle.Variante.DANGER);

    // Constructeur
    public CoachPanel() {
        // Constructeur de la classe mère : panneau en BorderLayout
        super(new BorderLayout());
        // Transparent : on voit le fond de ce qui est derrière
        setOpaque(false);
        // En-tête de page (titre, sous-titre, boutons) placé en haut
        add(Theme.creerEntete("Coachs", "L'équipe d'encadrement et ses spécialités.",
                btnSupprimer, btnModifier, btnAjouter), BorderLayout.NORTH);
        // Barre de recherche
        JPanel filtres = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        // Transparent : on voit le fond de ce qui est derrière
        filtres.setOpaque(false);
        // Icône loupe grise devant le champ de recherche
        filtres.add(new JLabel(Images.icone("chercher", Theme.TEXTE_SECONDAIRE)));
        // Ajoute txtRecherche dans filtres
        filtres.add(txtRecherche);
        // Info-bulle affichée au survol de txtRecherche
        txtRecherche.setToolTipText("Rechercher par nom, matricule ou spécialité");
        // Couleur du texte de lblCompteur
        lblCompteur.setForeground(Theme.TEXTE_SECONDAIRE);
        // Panneau barre en BorderLayout
        JPanel barre = new JPanel(new BorderLayout());
        // Transparent : on voit le fond de ce qui est derrière
        barre.setOpaque(false);
        // Place filtres à gauche (WEST)
        barre.add(filtres, BorderLayout.WEST);
        // Place lblCompteur à droite (EAST)
        barre.add(lblCompteur, BorderLayout.EAST);
        // Carte
        CartePanel carte = new CartePanel(new BorderLayout(0, 14));
        // Place barre en haut (NORTH)
        carte.add(barre, BorderLayout.NORTH);
        // Tableau table avec barres de défilement, au centre de carte
        carte.add(Theme.creerScroll(table), BorderLayout.CENTER);
        // Place carte au centre (CENTER)
        add(carte, BorderLayout.CENTER);
        // Applique le style de la charte à table
        Theme.styliserTable(table);
        // Evénements
        btnAjouter.addActionListener(this);
        // Le clic sur btnModifier sera traité par actionPerformed de cette classe
        btnModifier.addActionListener(this);
        // Le clic sur btnSupprimer sera traité par actionPerformed de cette classe
        btnSupprimer.addActionListener(this);
        // KeyListener (classe anonyme héritant de KeyAdapter) sur txtRecherche
        txtRecherche.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                // Recharge les données affichées
                rafraichir();
            }
        });
        // Double-clic = modifier
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                // Double-clic sur une ligne
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    // Appelle la méthode correspondante de cette classe
                    modifier();
                }
            }
        });
    }

    // Recharge selon la recherche
    @Override
    public void rafraichir() {
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Recherche en base selon le texte saisi
            List<Coach> liste = dao.rechercher(txtRecherche.getText().trim());
            // Affiche les nouvelles lignes dans le tableau (modele)
            modele.setLignes(liste);
            // Met à jour le texte de lblCompteur
            lblCompteur.setText(liste.size() + " coach(s)");
        } catch (SQLException e) {
            // Affiche l'erreur de base de données et l'écrit dans le journal
            Messages.erreurSQL(this, e);
        }
    }

    // Coach sélectionné ou null
    private Coach selection() {
        // Indice de la ligne sélectionnée (-1 si aucune)
        int ligne = table.getSelectedRow();
        // Aucune ligne sélectionnée
        if (ligne < 0) {
            // Affiche un avertissement à l'utilisateur
            Messages.avertissement(this, "Sélectionne d'abord un coach dans la liste.");
            // Renvoie null (rien à renvoyer)
            return null;
        }
        return modele.getLigne(table.convertRowIndexToModel(ligne));
    }

    // Modification
    private void modifier() {
        // Elément sélectionné dans le tableau (null + message si aucun)
        Coach c = selection();
        // Coach sélectionné ET formulaire enregistré
        if (c != null && new CoachDialog(SwingUtilities.getWindowAncestor(this), c).afficher()) {
            // Recharge les données affichées
            rafraichir();
        }
    }

    // Aiguillage
    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnAjouter) {
            // Création
            if (new CoachDialog(SwingUtilities.getWindowAncestor(this), null).afficher()) {
                // Recharge les données affichées
                rafraichir();
            }
        } else if (e.getSource() == btnModifier) {
            // Appelle la méthode correspondante de cette classe
            modifier();
        } else if (e.getSource() == btnSupprimer) {
            // Elément sélectionné dans le tableau (null + message si aucun)
            Coach c = selection();
            // | !Messages.confirmer(|Rien de sélectionné, ou réponse Non : on s'arrête
            if (c == null || !Messages.confirmer(this, "Supprimer le coach " + c.getNomComplet() + " ?")) {
                // Sortie immédiate de la méthode
                return;
            }
            // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
            try {
                // Peut être refusé si le coach anime des séances
                dao.supprimer(c.getId());
                // Recharge les données affichées
                rafraichir();
            } catch (SQLException ex) {
                // Affiche l'erreur de base de données et l'écrit dans le journal
                Messages.erreurSQL(this, ex);
            } catch (RegleMetierException ex) {
                // Affiche le message de la règle métier non respectée
                Messages.avertissement(this, ex.getMessage());
            }
        }
    }
}