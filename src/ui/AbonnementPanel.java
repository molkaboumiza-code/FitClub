package ui;

// AWT
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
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
import dao.AbonnementDAO;
import model.Abonnement;
import util.RegleMetierException;
import util.Validateur;

/**
 * Page « Abonnements » : liste avec état calculé, filtre, vente, renouvellement, résiliation.
 */
public class AbonnementPanel extends JPanel implements Rafraichissable, ActionListener {

    // DAO
    private final AbonnementDAO dao = new AbonnementDAO();
    // Modèle générique : une lambda décrit les colonnes
    private final ModeleTable<Abonnement> modele = new ModeleTable<>(
            new String[]{"Adhérent", "N°", "Type", "Début", "Fin", "Reste", "Tarif", "État"},
            ab -> new Object[]{
                    ab.getAdherent().getNomComplet(),
                    ab.getAdherent().getNumero(),
                    ab.getType().getLibelle(),
                    Validateur.formater(ab.getDateDebut()),
                    Validateur.formater(ab.getDateFin()),
                    // Pas de compte à rebours pour un abonnement résilié ou expiré
                    ab.joursRestants() >= 0 && !ab.getEtatAffichage().equals("Résilié") ? ab.joursRestants() + " j" : "—",
                    String.format("%.2f DT", ab.getTarif()),
                    ab.getEtatAffichage()});
    // Tableau
    private final JTable table = new JTable(modele);
    // Filtres
    private final JTextField txtRecherche = Theme.creerChamp(22);
    // Liste déroulante cmbEtat (contient des String)
    private final JComboBox<String> cmbEtat = new JComboBox<>(
            new String[]{"Tous les états", "Actif", "Expire bientôt", "À venir", "Expiré", "Résilié"});
    // Libellé lblCompteur, mis à jour par le code
    private final JLabel lblCompteur = new JLabel();
    // Boutons
    private final BoutonStyle btnNouveau = new BoutonStyle("Nouvel abonnement", "ajouter");
    // Bouton « Renouveler »
    private final BoutonStyle btnRenouveler = new BoutonStyle("Renouveler", "actualiser", BoutonStyle.Variante.SECONDAIRE);
    // Bouton « Résilier »
    private final BoutonStyle btnResilier = new BoutonStyle("Résilier", "supprimer", BoutonStyle.Variante.DANGER);
    // Bouton « Exporter »
    private final BoutonStyle btnExporter = new BoutonStyle("Exporter", "exporter", BoutonStyle.Variante.SECONDAIRE);

    // Constructeur
    public AbonnementPanel() {
        // Constructeur de la classe mère : panneau en BorderLayout
        super(new BorderLayout());
        // Transparent : on voit le fond de ce qui est derrière
        setOpaque(false);
        // En-tête
        add(Theme.creerEntete("Abonnements", "Mensuel, trimestriel ou annuel : vente, renouvellement et résiliation.",
                btnExporter, btnResilier, btnRenouveler, btnNouveau), BorderLayout.NORTH);
        // Barre de filtres
        JPanel filtres = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        // Transparent : on voit le fond de ce qui est derrière
        filtres.setOpaque(false);
        // Icône loupe grise devant le champ de recherche
        filtres.add(new JLabel(Images.icone("chercher", Theme.TEXTE_SECONDAIRE)));
        // Ajoute txtRecherche dans filtres
        filtres.add(txtRecherche);
        // Ajoute cmbEtat dans filtres
        filtres.add(cmbEtat);
        // Info-bulle affichée au survol de txtRecherche
        txtRecherche.setToolTipText("Rechercher par nom, prénom ou numéro d'adhérent");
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
        // Style
        Theme.styliserTable(table);
        // Largeurs relatives des colonnes de table
        Theme.largeursColonnes(table, 170, 90, 100, 95, 95, 110, 95, 130);
        // Applique le style de la charte à cmbEtat
        Theme.styliserCombo(cmbEtat);
        // Evénements
        btnNouveau.addActionListener(this);
        // Le clic sur btnRenouveler sera traité par actionPerformed de cette classe
        btnRenouveler.addActionListener(this);
        // Le clic sur btnResilier sera traité par actionPerformed de cette classe
        btnResilier.addActionListener(this);
        // Le clic sur btnExporter sera traité par actionPerformed de cette classe
        btnExporter.addActionListener(this);
        // Lambda : au clic / changement de cmbEtat, exécute filtrer()
        cmbEtat.addActionListener(e -> filtrer());
        // KeyListener (classe anonyme héritant de KeyAdapter) sur txtRecherche
        txtRecherche.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                // Recharge les données affichées
                filtrer();
            }
        });
    }

    // Rechargement à l'ouverture de la page
    @Override
    public void rafraichir() {
        // Recharge les données affichées
        filtrer();
    }

    // Recherche SQL puis filtre sur l'état calculé
    private void filtrer() {
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Recherche par adhérent
            List<Abonnement> trouves = dao.rechercher(txtRecherche.getText().trim());
            // Etat demandé
            String etat = (String) cmbEtat.getSelectedItem();
            // Filtrage en Java (l'état « Expire bientôt » est calculé, pas stocké en base)
            List<Abonnement> resultat = new ArrayList<>();
            // Parcourt les abonnements trouvés
            for (Abonnement ab : trouves) {
                // | ab.getEtatAffichage().equals(etat)) {|« Tous les états » ou état identique : on garde la ligne
                if (cmbEtat.getSelectedIndex() == 0 || ab.getEtatAffichage().equals(etat)) {
                    // Construit l'objet à partir de la ligne et l'ajoute à la liste
                    resultat.add(ab);
                }
            }
            // Affichage
            modele.setLignes(resultat);
            // Met à jour le texte de lblCompteur
            lblCompteur.setText(resultat.size() + " abonnement(s)");
        } catch (SQLException e) {
            // Affiche l'erreur de base de données et l'écrit dans le journal
            Messages.erreurSQL(this, e);
        }
    }

    // Abonnement sélectionné ou null
    private Abonnement selection() {
        // Indice de la ligne sélectionnée (-1 si aucune)
        int ligne = table.getSelectedRow();
        // Aucune ligne sélectionnée
        if (ligne < 0) {
            // Affiche un avertissement à l'utilisateur
            Messages.avertissement(this, "Sélectionne d'abord un abonnement dans la liste.");
            // Renvoie null (rien à renvoyer)
            return null;
        }
        // Renvoie l'objet affiché à cette ligne (ou null)
        return modele.getLigne(table.convertRowIndexToModel(ligne));
    }

    // Vente d'un nouvel abonnement
    private void nouveau() {
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Le constructeur du dialogue lit les listes en base : il peut lever SQLException
            if (new AbonnementDialog(SwingUtilities.getWindowAncestor(this)).afficher()) {
                // Recharge les données affichées
                filtrer();
                // Confirme l'opération à l'utilisateur
                Messages.info(this, "Abonnement enregistré.");
            }
        } catch (SQLException e) {
            // Affiche l'erreur de base de données et l'écrit dans le journal
            Messages.erreurSQL(this, e);
        }
    }

    // Renouvellement de l'abonnement sélectionné
    private void renouveler() {
        // Elément sélectionné dans le tableau (null + message si aucun)
        Abonnement ab = selection();
        // ab absent (null)
        if (ab == null) {
            // Sortie immédiate de la méthode
            return;
        }
        // Confirmation avec le récapitulatif
        if (!Messages.confirmer(this, "Renouveler l'abonnement " + ab.getType().getLibelle() + " de "
                + ab.getAdherent().getNomComplet() + " ?\nTarif : " + String.format("%.2f DT", ab.getType().getTarif()))) {
            // Sortie immédiate de la méthode
            return;
        }
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Création du nouvel abonnement
            Abonnement nouveau = dao.renouveler(ab.getId());
            // Recharge les données affichées
            filtrer();
            // Confirme l'opération à l'utilisateur
            Messages.info(this, "Abonnement renouvelé du " + Validateur.formater(nouveau.getDateDebut())
                    + " au " + Validateur.formater(nouveau.getDateFin()) + ".");
        } catch (SQLException e) {
            // Affiche l'erreur de base de données et l'écrit dans le journal
            Messages.erreurSQL(this, e);
        } catch (RegleMetierException e) {
            // Affiche le message de la règle métier non respectée
            Messages.avertissement(this, e.getMessage());
        }
    }

    // Résiliation de l'abonnement sélectionné
    private void resilier() {
        // Elément sélectionné dans le tableau (null + message si aucun)
        Abonnement ab = selection();
        // ab absent (null)
        if (ab == null) {
            // Sortie immédiate de la méthode
            return;
        }
        // L'utilisateur a répondu Non : on s'arrête
        if (!Messages.confirmer(this, "Résilier l'abonnement de " + ab.getAdherent().getNomComplet() + " ?")) {
            // Sortie immédiate de la méthode
            return;
        }
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Résiliation transactionnelle en base
            dao.resilier(ab.getId());
            // Recharge les données affichées
            filtrer();
        } catch (SQLException e) {
            // Affiche l'erreur de base de données et l'écrit dans le journal
            Messages.erreurSQL(this, e);
        } catch (RegleMetierException e) {
            // Affiche le message de la règle métier non respectée
            Messages.avertissement(this, e.getMessage());
        }
    }

    // Aiguillage des boutons
    @Override
    public void actionPerformed(ActionEvent e) {
        // Composant qui a déclenché l'événement
        Object source = e.getSource();
        // Clic sur btnNouveau
        if (source == btnNouveau) {
            // Appelle la méthode correspondante de cette classe
            nouveau();
        } else if (source == btnRenouveler) {
            // Appelle la méthode correspondante de cette classe
            renouveler();
        } else if (source == btnResilier) {
            // Appelle la méthode correspondante de cette classe
            resilier();
        } else if (source == btnExporter) {
            // Export des abonnements affichés
            ExportUI.exporter(this, "fitclub-abonnements.csv",
                    new String[]{"Adhérent", "Numéro", "Type", "Début", "Fin", "Tarif (DT)", "État"},
                    modele.getLignes(),
                    ab -> new Object[]{ab.getAdherent().getNomComplet(), ab.getAdherent().getNumero(),
                            ab.getType().getLibelle(), Validateur.formater(ab.getDateDebut()),
                            Validateur.formater(ab.getDateFin()), ab.getTarif(), ab.getEtatAffichage()});
        }
    }
}