package ui;

// AWT / Swing
import java.awt.Window;
import java.awt.event.ItemEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.sql.SQLException;
import java.time.LocalDate;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import dao.AbonnementDAO;
import dao.AdherentDAO;
import dao.TypeAbonnementDAO;
import model.Adherent;
import model.TypeAbonnement;
import util.RegleMetierException;
import util.ValidationException;
import util.Validateur;

/**
 * Formulaire de vente d'un abonnement : adhérent, type, date de début.
 * La date de fin et le tarif sont calculés et affichés EN DIRECT pendant la saisie.
 */
public class AbonnementDialog extends DialogueFormulaire {

    // DAO utilisé à l'enregistrement
    private final AbonnementDAO dao = new AbonnementDAO();
    // Listes déroulantes typées (généricité : JComboBox<Adherent>)
    private final JComboBox<Adherent> cmbAdherent = new JComboBox<>();
    // Liste déroulante cmbType (contient des TypeAbonnement)
    private final JComboBox<TypeAbonnement> cmbType = new JComboBox<>();
    // Date de début saisie
    private final JTextField txtDebut = Theme.creerChamp(12);
    // Champs calculés, non modifiables
    private final JTextField txtFin = Theme.creerChamp(12);
    // Champ de saisie txtTarif
    private final JTextField txtTarif = Theme.creerChamp(12);

    // Constructeur
    public AbonnementDialog(Window parent) throws SQLException {
        // En-tête
        super(parent, "Nouvel abonnement", "La date de fin et le tarif sont calculés automatiquement.");
        // Remplissage des listes depuis la base (foreach sur les List renvoyées par les DAO)
        for (Adherent a : new AdherentDAO().trouverTous()) {
            // Ajoute un élément à la liste cmbAdherent
            cmbAdherent.addItem(a);
        }
        // Boucle foreach sur la liste renvoyée par TypeAbonnementDAO.trouverTous()
        for (TypeAbonnement t : new TypeAbonnementDAO().trouverTous()) {
            // Ajoute un élément à la liste cmbType
            cmbType.addItem(t);
        }
        // Style
        Theme.styliserCombo(cmbAdherent);
        // Applique le style de la charte à cmbType
        Theme.styliserCombo(cmbType);
        // Champs calculés en lecture seule
        txtFin.setEditable(false);
        // txtTarif : non modifiable
        txtTarif.setEditable(false);
        // Date du jour par défaut
        txtDebut.setText(Validateur.formater(LocalDate.now()));

        // Champs du formulaire
        ajouterChamp("Adhérent", cmbAdherent);
        // Ajoute le champ « Type d'abonnement » au formulaire
        ajouterChamp("Type d'abonnement", cmbType);
        // Ajoute le champ « Date de début (jj/mm/aaaa) » au formulaire
        ajouterChamp("Date de début (jj/mm/aaaa)", txtDebut);
        // Ajoute le champ « Date de fin (calculée) » au formulaire
        ajouterChamp("Date de fin (calculée)", txtFin);
        // Ajoute le champ « Tarif » au formulaire
        ajouterChamp("Tarif", txtTarif);

        // ItemListener (Chapitre 4) : appelé quand on choisit un autre type
        cmbType.addItemListener(e -> {
            // On ne réagit qu'à la SELECTION (pas à la désélection de l'ancien élément)
            if (e.getStateChange() == ItemEvent.SELECTED) {
                // Recalcule l'aperçu
                majApercu();
            }
        });
        // KeyListener : recalcul à chaque frappe dans la date
        txtDebut.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                // Recalcule l'aperçu
                majApercu();
            }
        });
        // Premier calcul
        majApercu();
    }

    // Met à jour la date de fin et le tarif affichés
    private void majApercu() {
        // Type choisi
        TypeAbonnement type = (TypeAbonnement) cmbType.getSelectedItem();
        // Pas de type (base vide) : rien à calculer
        if (type == null) {
            // Sortie immédiate de la méthode
            return;
        }
        // Tarif formaté
        txtTarif.setText(String.format("%.2f DT", type.getTarif()));
        // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
        try {
            // Conversion de la date saisie
            LocalDate debut = Validateur.date(txtDebut.getText(), "Date de début");
            // Calcul de la fin par la méthode métier du modèle
            txtFin.setText(Validateur.formater(type.calculerDateFin(debut)));
        } catch (ValidationException e) {
            // Saisie en cours ou invalide : on affiche un tiret
            txtFin.setText("—");
        }
    }

    // Enregistrement : validation puis création transactionnelle par le DAO
    @Override
    protected void enregistrer() throws ValidationException, RegleMetierException, SQLException {
        // Adhérent choisi
        Adherent adherent = (Adherent) cmbAdherent.getSelectedItem();
        // Type choisi
        TypeAbonnement type = (TypeAbonnement) cmbType.getSelectedItem();
        // Contrôles
        if (adherent == null || type == null) {
            // Lance une exception de validation : la suite n'est pas exécutée
            throw new ValidationException("Choisis un adhérent et un type d'abonnement.");
        }
        // Date validée
        LocalDate debut = Validateur.date(txtDebut.getText(), "Date de début");
        // Création (règles : suspendu, rétroactivité, chevauchement)
        dao.creer(adherent, type, debut);
    }
}