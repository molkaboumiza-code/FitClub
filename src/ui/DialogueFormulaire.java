package ui;

// AWT
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;
// Swing
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import util.RegleMetierException;
import util.ValidationException;

/**
 * Classe ABSTRAITE commune à tous les formulaires (adhérent, coach, activité, séance, abonnement).
 * Elle fournit l'en-tête sombre, la grille de champs et les boutons Enregistrer / Annuler.
 * Chaque formulaire concret ne code que la méthode enregistrer() : c'est le patron
 * « méthode modèle » (template method), une application directe du POLYMORPHISME.
 */
public abstract class DialogueFormulaire extends JDialog implements ActionListener {

    // Grille qui reçoit les champs (2 colonnes)
    private final JPanel formulaire;
    // Boutons du bas
    private final BoutonStyle btnEnregistrer;
    // Bouton Annuler
    private final BoutonStyle btnAnnuler;
    // Devient true si l'enregistrement a réussi
    private boolean valide = false;

    // Constructeur : fenêtre parente, titre et sous-titre
    public DialogueFormulaire(Window parent, String titre, String sousTitre) {
        // JDialog MODAL : tant qu'il est ouvert, on ne peut pas cliquer sur la fenêtre principale
        super(parent, titre, ModalityType.APPLICATION_MODAL);
        // Fermer avec la croix détruit simplement la boîte
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        // ---- En-tête sombre ----
        JPanel entete = new JPanel();
        // Libellés empilés verticalement
        entete.setLayout(new BoxLayout(entete, BoxLayout.Y_AXIS));
        // Fond sombre de la charte
        entete.setBackground(Theme.SIDEBAR);
        // Marge intérieure
        entete.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        // Titre blanc
        JLabel lblTitre = new JLabel(titre);
        // Police de lblTitre
        lblTitre.setFont(new Font("Segoe UI", Font.BOLD, 19));
        // Couleur du texte de lblTitre
        lblTitre.setForeground(Color.WHITE);
        // Sous-titre gris
        JLabel lblSousTitre = new JLabel(sousTitre);
        // Police de lblSousTitre
        lblSousTitre.setFont(Theme.SOUS_TITRE);
        // Couleur du texte de lblSousTitre
        lblSousTitre.setForeground(new Color(156, 163, 175));
        // Ajout dans l'en-tête
        entete.add(lblTitre);
        // Ajoute lblSousTitre dans entete
        entete.add(lblSousTitre);

        // ---- Grille des champs : nombre de lignes libre (0), 2 colonnes, espacements 18 x 14 ----
        formulaire = new JPanel(new GridLayout(0, 2, 18, 14));
        // Couleur de fond
        formulaire.setBackground(Color.WHITE);
        // Marges intérieures (haut, gauche, bas, droite)
        formulaire.setBorder(BorderFactory.createEmptyBorder(22, 24, 10, 24));

        // ---- Pied avec les boutons, alignés à droite ----
        JPanel pied = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        // Couleur de fond
        pied.setBackground(Color.WHITE);
        // Marges intérieures (haut, gauche, bas, droite)
        pied.setBorder(BorderFactory.createEmptyBorder(12, 24, 20, 24));
        // Bouton Annuler (blanc) et Enregistrer (orange)
        btnAnnuler = new BoutonStyle("Annuler", null, BoutonStyle.Variante.SECONDAIRE);
        // Bouton orange avec l'icône « valider »
        btnEnregistrer = new BoutonStyle("Enregistrer", "valider");
        // La boîte écoute ses deux boutons
        btnAnnuler.addActionListener(this);
        // Le clic sur btnEnregistrer sera traité par actionPerformed de cette classe
        btnEnregistrer.addActionListener(this);
        // Ajout dans le pied
        pied.add(btnAnnuler);
        // Ajoute btnEnregistrer dans pied
        pied.add(btnEnregistrer);

        // ---- Assemblage en BorderLayout ----
        JPanel racine = new JPanel(new BorderLayout());
        // Couleur de fond
        racine.setBackground(Color.WHITE);
        // Place entete en haut (NORTH)
        racine.add(entete, BorderLayout.NORTH);
        // Place formulaire au centre (CENTER)
        racine.add(formulaire, BorderLayout.CENTER);
        // Place pied en bas (SOUTH)
        racine.add(pied, BorderLayout.SOUTH);
        // Ce panneau devient le contenu de la boîte
        setContentPane(racine);
        // La touche Entrée déclenche « Enregistrer »
        getRootPane().setDefaultButton(btnEnregistrer);
    }

    // Ajoute un champ avec son libellé au-dessus (utilisée par les classes filles)
    protected void ajouterChamp(String libelle, JComponent champ) {
        // Petit bloc : libellé en haut, champ en dessous
        JPanel bloc = new JPanel(new BorderLayout(0, 6));
        // Transparent : on voit le fond de ce qui est derrière
        bloc.setOpaque(false);
        // Libellé gris en gras
        JLabel lbl = new JLabel(libelle);
        // Police de lbl
        lbl.setFont(Theme.GRAS);
        // Couleur du texte de lbl
        lbl.setForeground(Theme.TEXTE_SECONDAIRE);
        // Le champ est placé en HAUT d'un conteneur : si la ligne de la grille est plus haute
        // (ex : à côté d'un aperçu photo), le champ garde sa hauteur normale au lieu d'être étiré
        JPanel conteneur = new JPanel(new BorderLayout());
        // Transparent : on voit le fond de ce qui est derrière
        conteneur.setOpaque(false);
        // Place champ en haut (NORTH)
        conteneur.add(champ, BorderLayout.NORTH);
        // Assemblage du bloc
        bloc.add(lbl, BorderLayout.NORTH);
        // Place conteneur au centre (CENTER)
        bloc.add(conteneur, BorderLayout.CENTER);
        // Ajout dans la grille
        formulaire.add(bloc);
    }

    // Méthode ABSTRAITE : chaque formulaire valide ses champs et appelle son DAO
    protected abstract void enregistrer() throws ValidationException, RegleMetierException, SQLException;

    // Ouvre la boîte et attend sa fermeture ; renvoie true si l'enregistrement a réussi
    public boolean afficher() {
        // Calcule la taille idéale selon le contenu
        pack();
        // Largeur minimale pour que la boîte soit aérée
        setSize(Math.max(getWidth(), 560), getHeight());
        // Centre sur la fenêtre parente
        setLocationRelativeTo(getOwner());
        // Pas de redimensionnement
        setResizable(false);
        // Boîte modale : cette ligne BLOQUE jusqu'à la fermeture de la boîte
        setVisible(true);
        // Après la fermeture : on renvoie le résultat
        return valide;
    }

    // Gestion des clics sur les deux boutons
    @Override
    public void actionPerformed(ActionEvent e) {
        // Clic sur Annuler : on ferme sans rien faire
        if (e.getSource() == btnAnnuler) {
            // dispose ferme la boîte et libère ses ressources
            dispose();
            // Fin de la méthode
            return;
        }
        // Clic sur Enregistrer : on essaie, et on traite chaque type d'erreur différemment
        try {
            // Appel POLYMORPHE : c'est la méthode de la classe fille qui s'exécute
            enregistrer();
            // Pas d'exception : succès
            valide = true;
            // On ferme la boîte
            dispose();
        } catch (ValidationException ex) {
            // Saisie invalide : la boîte reste ouverte pour corriger
            Messages.avertissement(this, ex.getMessage());
        } catch (RegleMetierException ex) {
            // Règle métier violée
            Messages.avertissement(this, ex.getMessage());
        } catch (SQLException ex) {
            // Problème de base de données
            Messages.erreurSQL(this, ex);
        }
    }

    // Petit utilitaire : panneau transparent pour regrouper des composants sur une ligne
    protected static JPanel ligne(JComponent... composants) {
        // FlowLayout aligné à gauche, sans marge
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        // Transparent : on voit le fond de ce qui est derrière
        p.setOpaque(false);
        // Ajout de chaque composant
        for (JComponent c : composants) {
            // Ajoute c dans p
            p.add(c);
        }
        // Hauteur alignée sur celle d'un champ
        p.setPreferredSize(new Dimension(p.getPreferredSize().width, 36));
        // Renvoie la ligne
        return p;
    }
}