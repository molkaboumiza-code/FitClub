package ui;

// AWT / Swing
import java.awt.Window;
import java.sql.SQLException;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import dao.CoachDAO;
import model.Coach;
import util.RegleMetierException;
import util.ValidationException;
import util.Validateur;

/**
 * Formulaire d'ajout / modification d'un coach.
 */
public class CoachDialog extends DialogueFormulaire {

    // DAO
    private final CoachDAO dao = new CoachDAO();
    // Coach modifié (null = création)
    private final Coach coach;
    // Champs
    private final JTextField txtMatricule = Theme.creerChamp(14);
    // Champ de saisie txtNom
    private final JTextField txtNom = Theme.creerChamp(14);
    // Champ de saisie txtPrenom
    private final JTextField txtPrenom = Theme.creerChamp(14);
    // Champ de saisie txtTelephone
    private final JTextField txtTelephone = Theme.creerChamp(14);
    // Liste déroulante EDITABLE : on choisit une spécialité proposée ou on en tape une nouvelle
    private final JComboBox<String> cmbSpecialite = new JComboBox<>(new String[]{
            "Musculation", "Yoga & Pilates", "Boxe", "Cardio & Danse", "Cross-training", "Natation", "Préparation physique"});

    // Constructeur
    public CoachDialog(Window parent, Coach existant) {
        // Constructeur de DialogueFormulaire : titre et sous-titre selon création / modification
        super(parent, existant == null ? "Nouveau coach" : "Modifier le coach",
                existant == null ? "Ajoute un membre à l'équipe d'encadrement." : "Modification de " + existant.getNomComplet());
        // Mémorise existant dans l'attribut coach
        this.coach = existant;
        // Saisie libre autorisée dans la liste
        cmbSpecialite.setEditable(true);
        // Applique le style de la charte à cmbSpecialite
        Theme.styliserCombo(cmbSpecialite);
        // Matricule automatique non modifiable
        txtMatricule.setEditable(false);
        // Champs
        ajouterChamp("Matricule", txtMatricule);
        // Ajoute le champ « Spécialité » au formulaire
        ajouterChamp("Spécialité", cmbSpecialite);
        // Ajoute le champ « Nom » au formulaire
        ajouterChamp("Nom", txtNom);
        // Ajoute le champ « Prénom » au formulaire
        ajouterChamp("Prénom", txtPrenom);
        // Ajoute le champ « Téléphone » au formulaire
        ajouterChamp("Téléphone", txtTelephone);
        // Pré-remplissage
        if (existant == null) {
            // Bloc surveillé : une exception levée ici est traitée par le catch correspondant
            try {
                // Met à jour le texte de txtMatricule
                txtMatricule.setText(dao.genererMatricule());
            } catch (SQLException e) {
                // Met à jour le texte de txtMatricule
                txtMatricule.setText("C-???");
            }
        } else {
            // Met à jour le texte de txtMatricule
            txtMatricule.setText(existant.getMatricule());
            // Sélectionne la bonne valeur dans cmbSpecialite
            cmbSpecialite.setSelectedItem(existant.getSpecialite());
            // Met à jour le texte de txtNom
            txtNom.setText(existant.getNom());
            // Met à jour le texte de txtPrenom
            txtPrenom.setText(existant.getPrenom());
            // Met à jour le texte de txtTelephone
            txtTelephone.setText(existant.getTelephone());
        }
    }

    // Validation + enregistrement
    @Override
    protected void enregistrer() throws ValidationException, RegleMetierException, SQLException {
        // Validation des saisies
        String nom = Validateur.texteObligatoire(txtNom.getText(), "Nom");
        // Valide la saisie et la convertit : prenom (ValidationException si invalide)
        String prenom = Validateur.texteObligatoire(txtPrenom.getText(), "Prénom");
        // Valide la saisie et la convertit : telephone (ValidationException si invalide)
        String telephone = Validateur.telephone(txtTelephone.getText());
        // getSelectedItem renvoie aussi le texte tapé à la main (liste éditable)
        String specialite = Validateur.texteObligatoire((String) cmbSpecialite.getSelectedItem(), "Spécialité");
        // Objet à enregistrer
        Coach c = (coach == null) ? new Coach() : coach;
        // Recopie matricule dans l'objet
        c.setMatricule(txtMatricule.getText().trim());
        // Recopie nom dans l'objet
        c.setNom(nom);
        // Recopie prenom dans l'objet
        c.setPrenom(prenom);
        // Recopie telephone dans l'objet
        c.setTelephone(telephone);
        // Recopie specialite dans l'objet
        c.setSpecialite(specialite);
        // DAO
        if (coach == null) {
            // INSERT en base via le DAO (peut lever RegleMetierException)
            dao.ajouter(c);
        } else {
            // UPDATE en base via le DAO (peut lever RegleMetierException)
            dao.modifier(c);
        }
    }
}