package dao;

// JDBC
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
// Dates
import java.time.LocalDate;
// Collections
import java.util.ArrayList;
import java.util.List;
import model.Activite;
import model.Coach;
import model.Seance;
import util.DatabaseManager;
import util.RegleMetierException;

/**
 * DAO des séances.
 * Règles : pas de séance dans le passé ; une salle et un coach ne peuvent pas avoir
 * deux séances dont les horaires se CHEVAUCHENT le même jour.
 */
public class SeanceDAO implements Dao<Seance> {

    // SELECT avec 2 JOINTURES (activité, coach) + 2 SOUS-REQUETES de comptage (inscrits, présents)
    private static final String SELECT_BASE = "SELECT s.id, s.date_seance, s.heure, s.salle, "
            + ActiviteDAO.COLONNES_JOINTURE + ", " + CoachDAO.COLONNES_JOINTURE + ", "
            + "(SELECT COUNT(*) FROM presence p WHERE p.id_seance = s.id) AS nb_inscrits, "
            + "(SELECT COUNT(*) FROM presence p WHERE p.id_seance = s.id AND p.present = TRUE) AS nb_presents "
            + "FROM seance s "
            + "JOIN activite act ON act.id = s.id_activite "
            + "JOIN coach c ON c.id = s.id_coach ";

    // CREATE
    @Override
    public void ajouter(Seance seance) throws SQLException, RegleMetierException {
        // Règles de planification (0 = nouvelle séance, rien à exclure)
        verifierPlanification(seance, 0);
        // Requête INSERT avec des ? (paramètres remplis plus bas : pas d'injection SQL)
        String sql = "INSERT INTO seance (id_activite, id_coach, date_seance, heure, salle) VALUES (?, ?, ?, ?, ?)";
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            // Remplit les ? communs avec les attributs de seance
            remplirParametres(ps, seance);
            // Exécute la requête (INSERT / UPDATE / DELETE)
            ps.executeUpdate();
            // Récupère la clé (id) générée par AUTO_INCREMENT
            try (ResultSet cles = ps.getGeneratedKeys()) {
                // S'il y a une ligne dans le résultat
                if (cles.next()) {
                    // Donne à seance l'id généré par MySQL
                    seance.setId(cles.getInt(1));
                }
            }
        }
    }

    // UPDATE
    @Override
    public void modifier(Seance seance) throws SQLException, RegleMetierException {
        // Mêmes règles, en ignorant la séance elle-même
        verifierPlanification(seance, seance.getId());
        // Requête UPDATE avec des ? (paramètres remplis plus bas : pas d'injection SQL)
        String sql = "UPDATE seance SET id_activite = ?, id_coach = ?, date_seance = ?, heure = ?, salle = ? WHERE id = ?";
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(sql)) {
            // Remplit les ? communs avec les attributs de seance
            remplirParametres(ps, seance);
            // Remplace le 6e ? de la requête par id
            ps.setInt(6, seance.getId());
            // Exécute ; 0 ligne touchée signifie que l'enregistrement n'existe plus
            if (ps.executeUpdate() == 0) {
                // Lance une exception métier : la suite de la méthode n'est pas exécutée
                throw new RegleMetierException("Cette séance n'existe plus.");
            }
        }
    }

    // DELETE (les inscriptions sont supprimées en cascade)
    @Override
    public void supprimer(int id) throws SQLException, RegleMetierException {
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement("DELETE FROM seance WHERE id = ?")) {
            // Remplace le 1er ? de la requête par id
            ps.setInt(1, id);
            // Exécute ; 0 ligne touchée signifie que l'enregistrement n'existe plus
            if (ps.executeUpdate() == 0) {
                // Lance une exception métier : la suite de la méthode n'est pas exécutée
                throw new RegleMetierException("Cette séance n'existe plus.");
            }
        }
    }

    // READ : une séance
    @Override
    public Seance trouverParId(int id) throws SQLException {
        // Liste d'au plus une séance
        List<Seance> liste = executer(SELECT_BASE + "WHERE s.id = ?", new Object[]{id});
        // Premier élément ou null
        return liste.isEmpty() ? null : liste.get(0);
    }

    // READ : toutes, les plus récentes d'abord
    @Override
    public List<Seance> trouverTous() throws SQLException {
        // Toutes les séances, les plus récentes d'abord
        return executer(SELECT_BASE + "ORDER BY s.date_seance DESC, s.heure", null);
    }

    // Filtre temporel utilisé par la page Séances et le tableau de bord
    public List<Seance> trouverParPeriode(String periode) throws SQLException {
        // switch sur le texte choisi dans la liste déroulante
        return switch (periode) {
            // Période « Aujourd'hui » : requête avec le filtre de date correspondant
            case "Aujourd'hui" -> executer(SELECT_BASE + "WHERE s.date_seance = CURDATE() ORDER BY s.heure", null);
            // Période « À venir » : requête avec le filtre de date correspondant
            case "À venir" -> executer(SELECT_BASE + "WHERE s.date_seance >= CURDATE() ORDER BY s.date_seance, s.heure", null);
            // Période « Passées » : requête avec le filtre de date correspondant
            case "Passées" -> executer(SELECT_BASE + "WHERE s.date_seance < CURDATE() ORDER BY s.date_seance DESC, s.heure", null);
            // « Toutes » : aucune restriction de date
            default -> trouverTous();
        };
    }

    // ======================= REGLES =======================

    // Vérifie la date et l'absence de chevauchement (salle et coach)
    private void verifierPlanification(Seance s, int idExclu) throws SQLException, RegleMetierException {
        // Pas de séance dans le passé
        if (s.getDate().isBefore(LocalDate.now())) {
            // Lance une exception métier : la suite de la méthode n'est pas exécutée
            throw new RegleMetierException("Impossible de planifier une séance dans le passé.");
        }
        // Deux créneaux [d1;f1] et [d2;f2] se chevauchent si d1 < f2 ET f1 > d2.
        // La fin d'une séance existante = heure + durée de son activité (ADDTIME + SEC_TO_TIME)
        String sql = "SELECT act.nom, s.heure, s.salle, s.id_coach FROM seance s JOIN activite act ON act.id = s.id_activite "
                + "WHERE s.date_seance = ? AND s.id <> ? AND (s.salle = ? OR s.id_coach = ?) "
                + "AND s.heure < ? AND ADDTIME(s.heure, SEC_TO_TIME(act.duree_min * 60)) > ? LIMIT 1";
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(sql)) {
            // 1er ? : la date date, convertie de LocalDate en java.sql.Date
            ps.setDate(1, Date.valueOf(s.getDate()));
            // Remplace le 2e ? de la requête par idExclu
            ps.setInt(2, idExclu);
            // Remplace le 3e ? de la requête par salle
            ps.setString(3, s.getSalle());
            // Remplace le 4e ? de la requête par l'id de coach
            ps.setInt(4, s.getCoach().getId());
            // Fin de la nouvelle séance
            ps.setTime(5, Time.valueOf(s.getHeureFin()));
            // Début de la nouvelle séance
            ps.setTime(6, Time.valueOf(s.getHeure()));
            // Exécute le SELECT ; le ResultSet sera fermé automatiquement
            try (ResultSet rs = ps.executeQuery()) {
                // Conflit trouvé : on précise si c'est la salle ou le coach
                if (rs.next()) {
                    // Même salle -> conflit de salle, sinon conflit de coach
                    String cause = rs.getString("salle").equals(s.getSalle())
                            ? "la salle « " + s.getSalle() + " » est déjà occupée"
                            : "le coach " + s.getCoach().getNomComplet() + " anime déjà une séance";
                    // Lance une exception métier : la suite de la méthode n'est pas exécutée
                    throw new RegleMetierException("Chevauchement d'horaires : " + cause + " ("
                            + rs.getString("nom") + " à " + rs.getTime("heure").toString().substring(0, 5) + ").");
                }
            }
        }
    }

    // ======================= OUTILS PRIVES =======================

    // Paramètres 1 à 5 communs INSERT / UPDATE
    private void remplirParametres(PreparedStatement ps, Seance s) throws SQLException {
        // Remplace le 1er ? de la requête par l'id de activite
        ps.setInt(1, s.getActivite().getId());
        // Remplace le 2e ? de la requête par l'id de coach
        ps.setInt(2, s.getCoach().getId());
        // 3e ? : la date date, convertie de LocalDate en java.sql.Date
        ps.setDate(3, Date.valueOf(s.getDate()));
        // LocalTime -> java.sql.Time
        ps.setTime(4, Time.valueOf(s.getHeure()));
        // Remplace le 5e ? de la requête par salle
        ps.setString(5, s.getSalle());
    }

    // Exécute un SELECT et construit les séances
    private List<Seance> executer(String sql, Object[] parametres) throws SQLException {
        // Liste vide qui recevra les résultats
        List<Seance> liste = new ArrayList<>();
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(sql)) {
            // S'il y a des paramètres à remplir
            if (parametres != null) {
                // Boucle sur chaque paramètre
                for (int i = 0; i < parametres.length; i++) {
                    // Remplit le ? n° i+1 (les ? sont numérotés à partir de 1) ; setObject choisit le type JDBC
                    ps.setObject(i + 1, parametres[i]);
                }
            }
            // Exécute le SELECT ; le ResultSet sera fermé automatiquement
            try (ResultSet rs = ps.executeQuery()) {
                // Parcourt chaque ligne du résultat (next() renvoie false à la fin)
                while (rs.next()) {
                    // Construit l'objet à partir de la ligne et l'ajoute à la liste
                    liste.add(lire(rs));
                }
            }
        }
        // Renvoie la liste construite
        return liste;
    }

    // Construit une Seance depuis la ligne courante
    private Seance lire(ResultSet rs) throws SQLException {
        // Coach de la séance
        Coach coach = CoachDAO.lire(rs, "c_");
        // Activité (son coach référent n'est pas chargé ici : inutile pour une séance)
        Activite activite = ActiviteDAO.lire(rs, null);
        // Séance
        Seance s = new Seance(rs.getInt("id"), activite, coach, rs.getDate("date_seance").toLocalDate(),
                rs.getTime("heure").toLocalTime(), rs.getString("salle"));
        // Compteurs calculés par les sous-requêtes
        s.setNbInscrits(rs.getInt("nb_inscrits"));
        // Recopie nbPresents dans l'objet
        s.setNbPresents(rs.getInt("nb_presents"));
        // Renvoie l'objet construit
        return s;
    }
}