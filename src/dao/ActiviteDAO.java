package dao;

// JDBC
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
// Collections
import java.util.ArrayList;
import java.util.List;
import model.Activite;
import model.Coach;
import util.DatabaseManager;
import util.RegleMetierException;

/**
 * DAO des activités, avec JOINTURE vers le coach référent (LEFT JOIN : une activité peut ne pas avoir de coach).
 */
public class ActiviteDAO implements Dao<Activite> {

    // Colonnes renommées de l'activité (alias de table : act)
    public static final String COLONNES_JOINTURE = "act.id AS act_id, act.nom AS act_nom, act.type AS act_type, "
            + "act.duree_min AS act_duree, act.capacite AS act_capacite, act.tarif AS act_tarif, act.image AS act_image";

    // SELECT de base : activité + son coach (LEFT JOIN garde les activités sans coach)
    private static final String SELECT_BASE = "SELECT " + COLONNES_JOINTURE + ", " + CoachDAO.COLONNES_JOINTURE
            + " FROM activite act LEFT JOIN coach c ON c.id = act.id_coach ";

    // CREATE
    @Override
    public void ajouter(Activite activite) throws SQLException, RegleMetierException {
        // Règle : nom unique
        verifierNomUnique(activite.getNom(), 0);
        // Requête INSERT avec des ? (paramètres remplis plus bas : pas d'injection SQL)
        String sql = "INSERT INTO activite (nom, type, duree_min, capacite, tarif, image, id_coach) VALUES (?, ?, ?, ?, ?, ?, ?)";
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            // Remplit les ? communs avec les attributs de activite
            remplirParametres(ps, activite);
            // Exécute la requête (INSERT / UPDATE / DELETE)
            ps.executeUpdate();
            // Récupère la clé (id) générée par AUTO_INCREMENT
            try (ResultSet cles = ps.getGeneratedKeys()) {
                // S'il y a une ligne dans le résultat
                if (cles.next()) {
                    // Donne à activite l'id généré par MySQL
                    activite.setId(cles.getInt(1));
                }
            }
        }
    }

    // UPDATE (inclut l'affectation du coach)
    @Override
    public void modifier(Activite activite) throws SQLException, RegleMetierException {
        // Règle : nom unique, sauf pour l'activité elle-même
        verifierNomUnique(activite.getNom(), activite.getId());
        // Requête UPDATE avec des ? (paramètres remplis plus bas : pas d'injection SQL)
        String sql = "UPDATE activite SET nom = ?, type = ?, duree_min = ?, capacite = ?, tarif = ?, image = ?, "
                + "id_coach = ? WHERE id = ?";
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(sql)) {
            // Remplit les ? communs avec les attributs de activite
            remplirParametres(ps, activite);
            // Remplace le 8e ? de la requête par id
            ps.setInt(8, activite.getId());
            // Exécute ; 0 ligne touchée signifie que l'enregistrement n'existe plus
            if (ps.executeUpdate() == 0) {
                // Lance une exception métier : la suite de la méthode n'est pas exécutée
                throw new RegleMetierException("Cette activité n'existe plus.");
            }
        }
    }

    // DELETE (les séances de l'activité sont supprimées en cascade)
    @Override
    public void supprimer(int id) throws SQLException, RegleMetierException {
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement("DELETE FROM activite WHERE id = ?")) {
            // Remplace le 1er ? de la requête par id
            ps.setInt(1, id);
            // Exécute ; 0 ligne touchée signifie que l'enregistrement n'existe plus
            if (ps.executeUpdate() == 0) {
                // Lance une exception métier : la suite de la méthode n'est pas exécutée
                throw new RegleMetierException("Cette activité n'existe plus.");
            }
        }
    }

    // READ : une activité
    @Override
    public Activite trouverParId(int id) throws SQLException {
        // Liste d'au plus une activité
        List<Activite> liste = executer(SELECT_BASE + "WHERE act.id = ?", new Object[]{id});
        // Premier élément, ou null si la liste est vide
        return liste.isEmpty() ? null : liste.get(0);
    }

    // READ : toutes
    @Override
    public List<Activite> trouverTous() throws SQLException {
        // Toutes les activités triées par nom, sans paramètre
        return executer(SELECT_BASE + "ORDER BY act.nom", null);
    }

    // Recherche par nom ou nom du coach, filtrée par type (« Tous » = pas de filtre)
    public List<Activite> rechercher(String motCle, String type) throws SQLException {
        // Motif LIKE : %texte% = « contient texte »
        String motif = "%" + motCle + "%";
        // Requête différente selon qu'on filtre ou non sur le type
        if (type == null || type.startsWith("Tous")) {
            // Pas de filtre de type : recherche sur le nom de l'activité ou du coach
            return executer(SELECT_BASE + "WHERE act.nom LIKE ? OR c.nom LIKE ? ORDER BY act.nom",
                    new Object[]{motif, motif});
        }
        // Filtre de type + recherche
        return executer(SELECT_BASE + "WHERE act.type = ? AND (act.nom LIKE ? OR c.nom LIKE ?) ORDER BY act.nom",
                new Object[]{type, motif, motif});
    }

    // Règle : nom unique
    private void verifierNomUnique(String nom, int idExclu) throws SQLException, RegleMetierException {
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement("SELECT COUNT(*) FROM activite WHERE nom = ? AND id <> ?")) {
            // Remplace le 1er ? de la requête par nom
            ps.setString(1, nom);
            // Remplace le 2e ? de la requête par idExclu
            ps.setInt(2, idExclu);
            // Exécute le SELECT ; le ResultSet sera fermé automatiquement
            try (ResultSet rs = ps.executeQuery()) {
                // Place le curseur sur la première (et unique) ligne du résultat
                rs.next();
                // Au moins une ligne trouvée : la valeur est déjà prise
                if (rs.getInt(1) > 0) {
                    // Lance une exception métier : la suite de la méthode n'est pas exécutée
                    throw new RegleMetierException("Une activité nommée « " + nom + " » existe déjà.");
                }
            }
        }
    }

    // Paramètres 1 à 7 communs INSERT / UPDATE
    private void remplirParametres(PreparedStatement ps, Activite a) throws SQLException {
        // Remplace le 1er ? de la requête par nom
        ps.setString(1, a.getNom());
        // Remplace le 2e ? de la requête par type
        ps.setString(2, a.getType());
        // Remplace le 3e ? de la requête par dureeMinutes
        ps.setInt(3, a.getDureeMinutes());
        // Remplace le 4e ? de la requête par capacite
        ps.setInt(4, a.getCapacite());
        // Remplace le 5e ? de la requête par tarif
        ps.setDouble(5, a.getTarif());
        // Remplace le 6e ? de la requête par image
        ps.setString(6, a.getImage());
        // Coach facultatif : setNull si aucun coach n'est affecté
        if (a.getCoach() == null) {
            // Met NULL dans la colonne (pas de coach)
            ps.setNull(7, Types.INTEGER);
        } else {
            // Remplace le 7e ? de la requête par l'id de coach
            ps.setInt(7, a.getCoach().getId());
        }
    }

    // Exécute un SELECT et construit la liste d'activités (avec leur coach)
    private List<Activite> executer(String sql, Object[] parametres) throws SQLException {
        // Liste vide qui recevra les résultats
        List<Activite> liste = new ArrayList<>();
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
                    // Le coach est lu avec le préfixe c_, puis donné à l'activité
                    liste.add(lire(rs, CoachDAO.lire(rs, "c_")));
                }
            }
        }
        // Renvoie la liste construite
        return liste;
    }

    // Construit une Activite depuis les colonnes act_... ; le coach est fourni par l'appelant
    public static Activite lire(ResultSet rs, Coach coach) throws SQLException {
        // Lit les colonnes act_... et appelle le constructeur complet
        return new Activite(rs.getInt("act_id"), rs.getString("act_nom"), rs.getString("act_type"),
                rs.getInt("act_duree"), rs.getInt("act_capacite"), rs.getDouble("act_tarif"),
                rs.getString("act_image"), coach);
    }
}