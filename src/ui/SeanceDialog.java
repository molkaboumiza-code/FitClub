package ui;

// AWT / Swing
import java.awt.Window;
import java.awt.event.ItemEvent;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import dao.ActiviteDAO;
import dao.CoachDAO;
import dao.SeanceDAO;
import model.Activite;
import model.Coach;
import model.Seance;
import util.RegleMetierException;
import util.ValidationException;
import util.Validateur;

/**
 * Formulaire de planification d'une séance : activité, coach, date, heure, salle.
 * Choisir une activité présélectionne automatiquement son coach référent.
 */
public class SeanceDialog extends DialogueFormulaire {

    // DAO
    private final SeanceDAO dao = new SeanceDAO();
    // Séance modifiée (null = création)
    private final Seance seance;
    // Champs
    private final JComboBox<Activite> cmbActivite = new JComboBox<>();
    // Liste déroulante cmbCoach (contient des Coach)
    private final JComboBox<Coach> cmbCoach = new JComboBox<>();
    // Champ de saisie txtDate
    private final JTextField txtDate = Theme.creerChamp(12);
    // Liste déroulante cmbHeure (contient des String)
    private final JComboBox<String> cmbHeure = new JComboBox<>();
    // Liste déroulante cmbSalle (contient des String)
    private final JComboBox<String> cmbSalle = new JComboBox<>(new String[]{
            "Salle A", "Salle B", "Studio Zen", "Ring", "Plateau Cardio"});

    // Constructeur
    public SeanceDialog(Window parent, Seance existante) throws SQLException {
        // Constructeur de DialogueFormulaire : titre et sous-titre selon création / modification
        super(parent, existante == null ? "Planifier une séance" : "Modifier la séance",
                "Les chevauchements de salle et de coach sont vérifiés automatiquement.");
        // Mémorise existante dans l'attribut seance
        this.seance = existante;
        // Remplissage des listes
        for (Activite a : new ActiviteDAO().trouverTous()) {
            // Ajoute un élément à la liste cmbActivite
            cmbActivite.addItem(a);
        }
        // Boucle foreach sur la liste renvoyée par CoachDAO.trouverTous()
        for (Coach c : new CoachDAO().trouverTous()) {
            // Ajoute un élément à la liste cmbCoach
            cmbCoach.addItem(c);
        }
        // Créneaux de 06:00 à 21:30, toutes les 30 minutes (boucle sur les heures)
        for (int h = 6; h <= 21; h++) {
            // Ajoute un élément à la liste cmbHeure
            cmbHeure.addItem(String.format("%02d:00", h));
            // Ajoute un élément à la liste cmbHeure
            cmbHeure.addItem(String.format("%02d:30", h));
        }
        // Salle : liste éditable
        cmbSalle.setEditable(true);
        // Style
        Theme.styliserCombo(cmbActivite);
        // Applique le style de la charte à cmbCoach
        Theme.styliserCombo(cmbCoach);
        // Applique le style de la charte à cmbHeure
        Theme.styliserCombo(cmbHeure);
        // Applique le style de la charte à cmbSalle
        Theme.styliserCombo(cmbSalle);
        // Champs
        ajouterChamp("Activité", cmbActivite);
        // Ajoute le champ « Coach » au formulaire
        ajouterChamp("Coach", cmbCoach);
        // Ajoute le champ « Date (jj/mm/aaaa) » au formulaire
        ajouterChamp("Date (jj/mm/aaaa)", txtDate);
        // Ajoute le champ « Heure de début » au formulaire
        ajouterChamp("Heure de début", cmbHeure);
        // Ajoute le champ « Salle » au formulaire
        ajouterChamp("Salle", cmbSalle);
        // ItemListener : choisir une activité présélectionne son coach
        cmbActivite.addItemListener(e -> {
            // Seulement à la sélection du nouvel élément
            if (e.getStateChange() == ItemEvent.SELECTED) {
                // Présélectionne le coach référent de l'activité
                selectionnerCoach(((Activite) e.getItem()).getCoach());
            }
        });
        // Pré-remplissage
        if (existante == null) {
            // Met à jour le texte de txtDate
            txtDate.setText(Validateur.formater(LocalDate.now().plusDays(1)));
            // Sélectionne la bonne valeur dans cmbHeure
            cmbHeure.setSelectedItem("18:00");
            // S'il y a au moins une activité
            if (cmbActivite.getItemCount() > 0) {
                // Présélectionne le coach référent de l'activité
                selectionnerCoach(((Activite) cmbActivite.getItemAt(0)).getCoach());
            }
        } else {
            // Sélection par id (les objets de la liste ne sont pas les mêmes instances)
            for (int i = 0; i < cmbActivite.getItemCount(); i++) {
                // Même id : c'est l'activité de la séance
                if (cmbActivite.getItemAt(i).getId() == existante.getActivite().getId()) {
                    // Sélectionne la bonne valeur dans cmbActivite
                    cmbActivite.setSelectedIndex(i);
                }
            }
            // Présélectionne le coach référent de l'activité
            selectionnerCoach(existante.getCoach());
            // Met à jour le texte de txtDate
            txtDate.setText(Validateur.formater(existante.getDate()));
            // Sélectionne la bonne valeur dans cmbHeure
            cmbHeure.setSelectedItem(existante.getHeure().toString().substring(0, 5));
            // Sélectionne la bonne valeur dans cmbSalle
            cmbSalle.setSelectedItem(existante.getSalle());
        }
    }

    // Sélectionne dans la liste le coach qui a le même id
    private void selectionnerCoach(Coach coach) {
        if (coach == null) {
            // Sortie immédiate de la méthode
            return;
        }
        // Parcourt les coachs de la liste
        for (int i = 0; i < cmbCoach.getItemCount(); i++) {
            // Même id : on le sélectionne
            if (cmbCoach.getItemAt(i).getId() == coach.getId()) {
                // Sélectionne la bonne valeur dans cmbCoach
                cmbCoach.setSelectedIndex(i);
            }
        }
    }

    // Validation + enregistrement
    @Override
    protected void enregistrer() throws ValidationException, RegleMetierException, SQLException {
        // Activité choisie
        Activite activite = (Activite) cmbActivite.getSelectedItem();
        // Coach choisi
        Coach coach = (Coach) cmbCoach.getSelectedItem();
        // | coach == null) {|Listes vides
        if (activite == null || coach == null) {
            // Lance une exception de validation : la suite n'est pas exécutée
            throw new ValidationException("Crée d'abord au moins une activité et un coach.");
        }
        // Valide la saisie et la convertit : date (ValidationException si invalide)
        LocalDate date = Validateur.date(txtDate.getText(), "Date");
        // « 18:30 » -> LocalTime
        LocalTime heure = LocalTime.parse((String) cmbHeure.getSelectedItem());
        // Valide la saisie et la convertit : salle (ValidationException si invalide)
        String salle = Validateur.texteObligatoire((String) cmbSalle.getSelectedItem(), "Salle");
        // Objet
        Seance s = (seance == null) ? new Seance() : seance;
        // Recopie activite dans l'objet
        s.setActivite(activite);
        // Recopie coach dans l'objet
        s.setCoach(coach);
        // Recopie date dans l'objet
        s.setDate(date);
        // Recopie heure dans l'objet
        s.setHeure(heure);
        // Recopie salle dans l'objet
        s.setSalle(salle);
        // DAO (règles : date passée, chevauchements)
        if (seance == null) {
            // INSERT en base via le DAO (peut lever RegleMetierException)
            dao.ajouter(s);
        } else {
            // UPDATE en base via le DAO (peut lever RegleMetierException)
            dao.modifier(s);
        }
    }
}