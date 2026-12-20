package ui;

// AWT / Swing
import java.awt.Window;
import java.sql.SQLException;
import java.time.LocalDate;
import javax.swing.ButtonGroup;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import dao.AdherentDAO;
import model.Adherent;
import model.EtatAdherent;
import util.RegleMetierException;
import util.ValidationException;
import util.Validateur;

/**
 * Formulaire d'ajout / modification d'un adhérent.
 * Hérite de DialogueFormulaire : il ne code QUE ses champs et sa méthode enregistrer().
 */
public class AdherentDialog extends DialogueFormulaire {

    // Accès aux données
    private final AdherentDAO dao = new AdherentDAO();
    // Adhérent modifié, ou null si on en crée un nouveau
    private final Adherent adherent;

    // Champs de saisie
    private final JTextField txtNumero = Theme.creerChamp(14);
    // Champ de saisie txtDate
    private final JTextField txtDate = Theme.creerChamp(14);
    // Champ de saisie txtNom
    private final JTextField txtNom = Theme.creerChamp(14);
    // Champ de saisie txtPrenom
    private final JTextField txtPrenom = Theme.creerChamp(14);
    // Champ de saisie txtTelephone
    private final JTextField txtTelephone = Theme.creerChamp(14);
    // Champ de saisie txtEmail
    private final JTextField txtEmail = Theme.creerChamp(14);
    // Boutons radio de l'état : un seul choix possible grâce au ButtonGroup
    private final JRadioButton rbActif = new JRadioButton("Actif");
    // Bouton radio rbSuspendu
    private final JRadioButton rbSuspendu = new JRadioButton("Suspendu");
    // Bouton radio rbInactif
    private final JRadioButton rbInactif = new JRadioButton("Inactif");

    // Constructeur : existant = null -> création, sinon modification
    public AdherentDialog(Window parent, Adherent existant) {
        // Titre et sous-titre différents selon le mode
        super(parent,
                existant == null ? "Nouvel adhérent" : "Modifier l'adhérent",
                existant == null ? "Renseigne les informations du nouveau membre."
                                 : "Modification de " + existant.getNomComplet());
        // Mémorise l'adhérent
        this.adherent = existant;

        // Le numéro est généré automatiquement : non modifiable
        txtNumero.setEditable(false);
        // Groupe des boutons radio (Chapitre 4 : ButtonGroup)
        ButtonGroup groupe = new ButtonGroup();
        // Ajoute rbActif dans groupe
        groupe.add(rbActif);
        // Ajoute rbSuspendu dans groupe
        groupe.add(rbSuspendu);
        // Ajoute rbInactif dans groupe
        groupe.add(rbInactif);
        // Radios transparents sur le fond blanc
        rbActif.setOpaque(false);
        // Transparent : on voit le fond de ce qui est derrière
        rbSuspendu.setOpaque(false);
        // Transparent : on voit le fond de ce qui est derrière
        rbInactif.setOpaque(false);

        // Ajout des champs dans la grille (2 par ligne)
        ajouterChamp("Numéro d'adhérent", txtNumero);
        // Ajoute le champ « Date d'inscription (jj/mm/aaaa) » au formulaire
        ajouterChamp("Date d'inscription (jj/mm/aaaa)", txtDate);
        // Ajoute le champ « Nom » au formulaire
        ajouterChamp("Nom", txtNom);
        // Ajoute le champ « Prénom » au formulaire
        ajouterChamp("Prénom", txtPrenom);
        // Ajoute le champ « Téléphone » au formulaire
        ajouterChamp("Téléphone", txtTelephone);
        // Ajoute le champ « Email » au formulaire
        ajouterChamp("Email", txtEmail);
        // Les 3 radios sur une même ligne
        ajouterChamp("État", ligne(rbActif, rbSuspendu, rbInactif));

        // Pré-remplissage
        if (existant == null) {
            // Création : numéro proposé + date du jour + état Actif
            try {
                // Met à jour le texte de txtNumero
                txtNumero.setText(dao.genererNumero());
            } catch (SQLException e) {
                // Si la base ne répond pas, le DAO générera le numéro à l'enregistrement
                txtNumero.setText("");
            }
            // Met à jour le texte de txtDate
            txtDate.setText(Validateur.formater(LocalDate.now()));
            // Sélectionne la bonne valeur dans rbActif
            rbActif.setSelected(true);
        } else {
            // Modification : on recopie les valeurs de l'objet dans les champs
            txtNumero.setText(existant.getNumero());
            // Met à jour le texte de txtDate
            txtDate.setText(Validateur.formater(existant.getDateInscription()));
            // Met à jour le texte de txtNom
            txtNom.setText(existant.getNom());
            // Met à jour le texte de txtPrenom
            txtPrenom.setText(existant.getPrenom());
            // Met à jour le texte de txtTelephone
            txtTelephone.setText(existant.getTelephone());
            // Met à jour le texte de txtEmail
            txtEmail.setText(existant.getEmail());
            // Coche le bon radio selon l'état
            rbActif.setSelected(existant.getEtat() == EtatAdherent.ACTIF);
            // Sélectionne la bonne valeur dans rbSuspendu
            rbSuspendu.setSelected(existant.getEtat() == EtatAdherent.SUSPENDU);
            // Sélectionne la bonne valeur dans rbInactif
            rbInactif.setSelected(existant.getEtat() == EtatAdherent.INACTIF);
        }
    }

    // Validation + enregistrement (appelée par DialogueFormulaire quand on clique sur Enregistrer)
    @Override
    protected void enregistrer() throws ValidationException, RegleMetierException, SQLException {
        // 1) Validation des saisies : chaque appel peut lancer une ValidationException
        String nom = Validateur.texteObligatoire(txtNom.getText(), "Nom");
        // Valide la saisie et la convertit : prenom (ValidationException si invalide)
        String prenom = Validateur.texteObligatoire(txtPrenom.getText(), "Prénom");
        // Valide la saisie et la convertit : telephone (ValidationException si invalide)
        String telephone = Validateur.telephone(txtTelephone.getText());
        // Valide la saisie et la convertit : email (ValidationException si invalide)
        String email = Validateur.email(txtEmail.getText());
        // Valide la saisie et la convertit : date (ValidationException si invalide)
        LocalDate date = Validateur.date(txtDate.getText(), "Date d'inscription");
        // Règle : pas de date d'inscription dans le futur
        if (date.isAfter(LocalDate.now())) {
            // Lance une exception de validation : la suite n'est pas exécutée
            throw new ValidationException("La date d'inscription ne peut pas être dans le futur.");
        }
        // 2) On remplit l'objet (nouveau ou existant)
        Adherent a = (adherent == null) ? new Adherent() : adherent;
        // Recopie numero dans l'objet
        a.setNumero(txtNumero.getText().trim());
        // Recopie nom dans l'objet
        a.setNom(nom);
        // Recopie prenom dans l'objet
        a.setPrenom(prenom);
        // Recopie telephone dans l'objet
        a.setTelephone(telephone);
        // Recopie email dans l'objet
        a.setEmail(email);
        // Recopie dateInscription dans l'objet
        a.setDateInscription(date);
        // Etat selon le radio coché
        if (rbSuspendu.isSelected()) {
            // Recopie etat dans l'objet
            a.setEtat(EtatAdherent.SUSPENDU);
        } else if (rbInactif.isSelected()) {
            // Recopie etat dans l'objet
            a.setEtat(EtatAdherent.INACTIF);
        } else {
            // Recopie etat dans l'objet
            a.setEtat(EtatAdherent.ACTIF);
        }
        // 3) Appel du DAO (peut lancer RegleMetierException si l'email est déjà pris)
        if (adherent == null) {
            // INSERT en base via le DAO (peut lever RegleMetierException)
            dao.ajouter(a);
        } else {
            // UPDATE en base via le DAO (peut lever RegleMetierException)
            dao.modifier(a);
        }
    }
}