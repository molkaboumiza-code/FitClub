package ui;

// AWT / Swing
import java.awt.Image;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.sql.SQLException;
// Collections : TreeSet = ensemble TRIE et SANS doublon (Chapitre 2)
import java.util.Set;
import java.util.TreeSet;
import javax.swing.ImageIcon;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextField;
import dao.ActiviteDAO;
import dao.CoachDAO;
import model.Activite;
import model.Coach;
import util.RegleMetierException;
import util.ValidationException;
import util.Validateur;

/**
 * Formulaire d'activité : caractéristiques, affectation d'un coach et choix de la photo avec aperçu.
 */
public class ActiviteDialog extends DialogueFormulaire {

    // Texte de la ligne « pas de coach » dans la liste
    private static final String AUCUN_COACH = "— Aucun coach —";
    // Images réservées à l'interface, à ne pas proposer pour une activité
    private static final Set<String> IMAGES_RESERVEES = Set.of("hero", "banniere", "stats", "logo");

    // DAO
    private final ActiviteDAO dao = new ActiviteDAO();
    // Activité modifiée (null = création)
    private final Activite activite;
    // Champs
    private final JTextField txtNom = Theme.creerChamp(14);
    // Liste déroulante cmbType (contient des String)
    private final JComboBox<String> cmbType = new JComboBox<>(new String[]{
            "Musculation", "Cardio", "Bien-être", "Combat", "Danse", "Cross-training"});
    // Champ de saisie txtDuree
    private final JTextField txtDuree = Theme.creerChamp(14);
    // Champ de saisie txtCapacite
    private final JTextField txtCapacite = Theme.creerChamp(14);
    // Champ de saisie txtTarif
    private final JTextField txtTarif = Theme.creerChamp(14);
    // JComboBox<Object> : contient une String (« Aucun coach ») ET des objets Coach
    private final JComboBox<Object> cmbCoach = new JComboBox<>();
    // Liste déroulante cmbImage (contient des String)
    private final JComboBox<String> cmbImage = new JComboBox<>();
    // Aperçu de la photo
    private final JLabel lblApercu = new JLabel();

    // Constructeur
    public ActiviteDialog(Window parent, Activite existant) throws SQLException {
        // Constructeur de DialogueFormulaire : titre et sous-titre selon création / modification
        super(parent, existant == null ? "Nouvelle activité" : "Modifier l'activité",
                existant == null ? "Décris l'activité et affecte-lui un coach." : "Modification de « " + existant.getNom() + " »");
        // Mémorise existant dans l'attribut activite
        this.activite = existant;
        // Type : liste éditable
        cmbType.setEditable(true);
        // Coachs : première ligne « aucun », puis les coachs de la base
        cmbCoach.addItem(AUCUN_COACH);
        // Boucle foreach sur la liste renvoyée par CoachDAO.trouverTous()
        for (Coach c : new CoachDAO().trouverTous()) {
            // Ajoute un élément à la liste cmbCoach
            cmbCoach.addItem(c);
        }
        // Images disponibles : on lit le contenu du dossier (Chapitre 3 : java.io.File)
        Set<String> noms = new TreeSet<>();
        // Liste les fichiers du dossier des photos (null si le dossier n'existe pas)
        File[] fichiers = new File("resources/images").listFiles();
        if (fichiers != null) {
            // Parcourt chaque fichier
            for (File f : fichiers) {
                // Nom sans extension : « yoga.jpg » -> « yoga »
                String nom = f.getName().replaceFirst("\\.[^.]+$", "");
                // On ignore les images de l'interface (hero, logo...)
                if (!IMAGES_RESERVEES.contains(nom)) {
                    // TreeSet : yoga.png et yoga.jpg ne donnent qu'un seul « yoga », et la liste est triée
                    noms.add(nom);
                }
            }
        }
        // Ajoute chaque nom (déjà trié par le TreeSet) dans la liste
        for (String nom : noms) {
            // Ajoute un élément à la liste cmbImage
            cmbImage.addItem(nom);
        }
        // Style
        Theme.styliserCombo(cmbType);
        // Applique le style de la charte à cmbCoach
        Theme.styliserCombo(cmbCoach);
        // Applique le style de la charte à cmbImage
        Theme.styliserCombo(cmbImage);
        // Champs
        ajouterChamp("Nom de l'activité", txtNom);
        // Ajoute le champ « Type » au formulaire
        ajouterChamp("Type", cmbType);
        // Ajoute le champ « Durée (minutes) » au formulaire
        ajouterChamp("Durée (minutes)", txtDuree);
        // Ajoute le champ « Capacité (places par séance) » au formulaire
        ajouterChamp("Capacité (places par séance)", txtCapacite);
        // Ajoute le champ « Tarif à la séance (DT) » au formulaire
        ajouterChamp("Tarif à la séance (DT)", txtTarif);
        // Ajoute le champ « Coach référent » au formulaire
        ajouterChamp("Coach référent", cmbCoach);
        // Ajoute le champ « Photo » au formulaire
        ajouterChamp("Photo", cmbImage);
        // Ajoute le champ « Aperçu » au formulaire
        ajouterChamp("Aperçu", lblApercu);
        // Changement de photo : mise à jour de l'aperçu (lambda)
        cmbImage.addActionListener(e -> majApercu());
        // Pré-remplissage
        if (existant != null) {
            // Met à jour le texte de txtNom
            txtNom.setText(existant.getNom());
            // Sélectionne la bonne valeur dans cmbType
            cmbType.setSelectedItem(existant.getType());
            // Met à jour le texte de txtDuree
            txtDuree.setText(String.valueOf(existant.getDureeMinutes()));
            // Met à jour le texte de txtCapacite
            txtCapacite.setText(String.valueOf(existant.getCapacite()));
            // Met à jour le texte de txtTarif
            txtTarif.setText(String.valueOf(existant.getTarif()));
            // Sélectionne la bonne valeur dans cmbImage
            cmbImage.setSelectedItem(existant.getImage());
            // Sélectionne le coach qui a le même id
            for (int i = 1; i < cmbCoach.getItemCount(); i++) {
                // Elément n° i, converti en Coach (cast)
                Coach c = (Coach) cmbCoach.getItemAt(i);
                // Même id que le coach de l'activité : on le sélectionne
                if (existant.getCoach() != null && c.getId() == existant.getCoach().getId()) {
                    // Sélectionne la bonne valeur dans cmbCoach
                    cmbCoach.setSelectedIndex(i);
                }
            }
        }
        // Recalcule l'aperçu
        majApercu();
    }

    // Affiche une vignette de la photo choisie
    private void majApercu() {
        String nom = (String) cmbImage.getSelectedItem();
        BufferedImage image = (nom == null) ? null : Images.image(nom);
        // Vignette 160 x 100 px, ou rien si pas d'image
        lblApercu.setIcon(image == null ? null : new ImageIcon(image.getScaledInstance(160, 100, Image.SCALE_SMOOTH)));
    }

    // Validation + enregistrement
    @Override
    protected void enregistrer() throws ValidationException, RegleMetierException, SQLException {
        // Validation (valeurs positives)
        String nom = Validateur.texteObligatoire(txtNom.getText(), "Nom");
        // Valide la saisie et la convertit : type (ValidationException si invalide)
        String type = Validateur.texteObligatoire((String) cmbType.getSelectedItem(), "Type");
        // Valide la saisie et la convertit : duree (ValidationException si invalide)
        int duree = Validateur.entierPositif(txtDuree.getText(), "Durée");
        // Valide la saisie et la convertit : capacite (ValidationException si invalide)
        int capacite = Validateur.entierPositif(txtCapacite.getText(), "Capacité");
        // Valide la saisie et la convertit : tarif (ValidationException si invalide)
        double tarif = Validateur.decimalPositif(txtTarif.getText(), "Tarif");
        // Règles de cohérence
        if (duree > 240) {
            // Lance une exception de validation : la suite n'est pas exécutée
            throw new ValidationException("Une séance ne peut pas durer plus de 4 heures.");
        }
        // Capacité trop grande
        if (capacite > 100) {
            // Lance une exception de validation : la suite n'est pas exécutée
            throw new ValidationException("La capacité maximale est de 100 places.");
        }
        // Objet
        Activite a = (activite == null) ? new Activite() : activite;
        // Recopie nom dans l'objet
        a.setNom(nom);
        // Recopie type dans l'objet
        a.setType(type);
        // Recopie dureeMinutes dans l'objet
        a.setDureeMinutes(duree);
        // Recopie capacite dans l'objet
        a.setCapacite(capacite);
        // Recopie tarif dans l'objet
        a.setTarif(tarif);
        // Recopie image dans l'objet
        a.setImage(cmbImage.getSelectedItem() == null ? "defaut" : (String) cmbImage.getSelectedItem());
        // instanceof : l'élément choisi est-il un Coach ou la String « Aucun coach » ?
        Object choix = cmbCoach.getSelectedItem();
        // Recopie coach dans l'objet
        a.setCoach(choix instanceof Coach ? (Coach) choix : null);
        // DAO
        if (activite == null) {
            // INSERT en base via le DAO (peut lever RegleMetierException)
            dao.ajouter(a);
        } else {
            // UPDATE en base via le DAO (peut lever RegleMetierException)
            dao.modifier(a);
        }
    }
}