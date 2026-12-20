package dao;

// JDBC
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
// Collections
import java.util.ArrayList;
import java.util.List;
import model.Coach;
import util.DatabaseManager;
import util.RegleMetierException;

/**
 * DAO des coachs.
 * Règles : matricule unique ; on ne supprime pas un coach qui anime des séances.
 */
public class CoachDAO implements Dao<Coach> {

    // Colonnes de la table seule
    private static final String COLONNES = "id, matricule, nom, prenom, specialite, telephone";

    // Colonnes renommées pour les jointures (alias de table : c)
    public static final String COLONNES_JOINTURE = "c.id AS c_id, c.matricule AS c_matricule, c.nom AS c_nom, "
            + "c.prenom AS c_prenom, c.specialite AS c_specialite, c.telephone AS c_telephone";

    // CREATE
    @Override
    public void ajouter(Coach coach) throws SQLException, RegleMetierException {
        // Règle : matricule unique
        verifierMatriculeUnique(coach.getMatricule(), 0);
        // INSERT paramétré
        String sql = "INSERT INTO coach (matricule, nom, prenom, specialite, telephone) VALUES (?, ?, ?, ?, ?)";
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            // Paramètres 1 à 5
            remplirParametres(ps, coach);
            // Exécute la requête (INSERT / UPDATE / DELETE)
            ps.executeUpdate();
            // Id généré
            try (ResultSet cles = ps.getGeneratedKeys()) {
                // S'il y a une ligne dans le résultat
                if (cles.next()) {
                    // Donne à coach l'id généré par MySQL
                    coach.setId(cles.getInt(1));
                }
            }
        }
    }

    // UPDATE
    @Override
    public void modifier(Coach coach) throws SQLException, RegleMetierException {
        // Matricule unique sauf pour lui-même
        verifierMatriculeUnique(coach.getMatricule(), coach.getId());
        // Requête UPDATE avec des ? (paramètres remplis plus bas : pas d'injection SQL)
        String sql = "UPDATE coach SET matricule = ?, nom = ?, prenom = ?, specialite = ?, telephone = ? WHERE id = ?";
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(sql)) {
            // Remplit les ? communs avec les attributs de coach
            remplirParametres(ps, coach);
            // Condition WHERE
            ps.setInt(6, coach.getId());
            // Exécute ; 0 ligne touchée signifie que l'enregistrement n'existe plus
            if (ps.executeUpdate() == 0) {
                // Lance une exception métier : la suite de la méthode n'est pas exécutée
                throw new RegleMetierException("Ce coach n'existe plus.");
            }
        }
    }

    // DELETE avec vérification des références
    @Override
    public void supprimer(int id) throws SQLException, RegleMetierException {
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection()) {
            // 1) Le coach anime-t-il des séances ?
            try (PreparedStatement ps = connexion.prepareStatement("SELECT COUNT(*) FROM seance WHERE id_coach = ?")) {
                // Remplace le 1er ? de la requête par id
                ps.setInt(1, id);
                // Exécute le SELECT ; le ResultSet sera fermé automatiquement
                try (ResultSet rs = ps.executeQuery()) {
                    // Place le curseur sur la première (et unique) ligne du résultat
                    rs.next();
                    // Si oui, suppression interdite
                    int nb = rs.getInt(1);
                    // Si oui, suppression interdite
                    if (nb > 0) {
                        // Lance une exception métier : la suite de la méthode n'est pas exécutée
                        throw new RegleMetierException("Suppression impossible : ce coach anime " + nb
                                + " séance(s). Réaffecte ou supprime d'abord ses séances.");
                    }
                }
            }
            // 2) Suppression (ses activités passent « sans coach » grâce à ON DELETE SET NULL)
            try (PreparedStatement ps = connexion.prepareStatement("DELETE FROM coach WHERE id = ?")) {
                // Remplace le 1er ? de la requête par id
                ps.setInt(1, id);
                // Exécute la requête (INSERT / UPDATE / DELETE)
                ps.executeUpdate();
            }
        }
    }

    // READ : un coach
    @Override
    public Coach trouverParId(int id) throws SQLException {
        // Requête SELECT avec des ? (paramètres remplis plus bas : pas d'injection SQL)
        String sql = "SELECT " + COLONNES + " FROM coach WHERE id = ?";
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(sql)) {
            // Remplace le 1er ? de la requête par id
            ps.setInt(1, id);
            // Exécute le SELECT ; le ResultSet sera fermé automatiquement
            try (ResultSet rs = ps.executeQuery()) {
                // Une ligne -> objet Coach, sinon null
                return rs.next() ? lire(rs, "") : null;
            }
        }
    }

    // READ : tous les coachs
    @Override
    public List<Coach> trouverTous() throws SQLException {
        // Recherche vide = tout
        return rechercher("");
    }

    // Recherche par nom, prénom, matricule ou spécialité
    public List<Coach> rechercher(String motCle) throws SQLException {
        // Requête SELECT avec des ? (paramètres remplis plus bas : pas d'injection SQL)
        String sql = "SELECT " + COLONNES + " FROM coach "
                + "WHERE nom LIKE ? OR prenom LIKE ? OR matricule LIKE ? OR specialite LIKE ? ORDER BY nom, prenom";
        // Motif LIKE : %texte% = « contient texte »
        String motif = "%" + motCle + "%";
        // Liste vide qui recevra les résultats
        List<Coach> liste = new ArrayList<>();
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(sql)) {
            // Boucle de 1 à 4 : les 4 ? reçoivent le même motif
            for (int i = 1; i <= 4; i++) {
                // Le ? n° i reçoit le motif de recherche
                ps.setString(i, motif);
            }
            // Exécute le SELECT ; le ResultSet sera fermé automatiquement
            try (ResultSet rs = ps.executeQuery()) {
                // Parcourt chaque ligne du résultat (next() renvoie false à la fin)
                while (rs.next()) {
                    // Construit l'objet à partir de la ligne et l'ajoute à la liste
                    liste.add(lire(rs, ""));
                }
            }
        }
        // Renvoie la liste construite
        return liste;
    }

    // Prochain matricule libre : C-006...
    public String genererMatricule() throws SQLException {
        // Partie numérique après « C- » (à partir du 3e caractère)
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(matricule, 3) AS UNSIGNED)), 0) + 1 FROM coach";
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Statement simple : la requête n'a aucun paramètre
             Statement st = connexion.createStatement();
             // Exécute le SELECT et récupère le résultat
             ResultSet rs = st.executeQuery(sql)) {
            // Place le curseur sur la première (et unique) ligne du résultat
            rs.next();
            // Format sur 3 chiffres : 6 -> C-006
            return String.format("C-%03d", rs.getInt(1));
        }
    }

    // Règle : matricule unique
    private void verifierMatriculeUnique(String matricule, int idExclu) throws SQLException, RegleMetierException {
        // Requête SELECT avec des ? (paramètres remplis plus bas : pas d'injection SQL)
        String sql = "SELECT COUNT(*) FROM coach WHERE matricule = ? AND id <> ?";
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(sql)) {
            // Remplace le 1er ? de la requête par matricule
            ps.setString(1, matricule);
            // Remplace le 2e ? de la requête par idExclu
            ps.setInt(2, idExclu);
            // Exécute le SELECT ; le ResultSet sera fermé automatiquement
            try (ResultSet rs = ps.executeQuery()) {
                // Place le curseur sur la première (et unique) ligne du résultat
                rs.next();
                // Au moins une ligne trouvée : la valeur est déjà prise
                if (rs.getInt(1) > 0) {
                    // Lance une exception métier : la suite de la méthode n'est pas exécutée
                    throw new RegleMetierException("Le matricule « " + matricule + " » existe déjà.");
                }
            }
        }
    }

    // Paramètres communs INSERT / UPDATE
    private void remplirParametres(PreparedStatement ps, Coach c) throws SQLException {
        // Remplace le 1er ? de la requête par matricule
        ps.setString(1, c.getMatricule());
        // Remplace le 2e ? de la requête par nom
        ps.setString(2, c.getNom());
        // Remplace le 3e ? de la requête par prenom
        ps.setString(3, c.getPrenom());
        // Remplace le 4e ? de la requête par specialite
        ps.setString(4, c.getSpecialite());
        // Remplace le 5e ? de la requête par telephone
        ps.setString(5, c.getTelephone());
    }

    // Construit un Coach depuis la ligne courante ; renvoie null si la jointure (LEFT JOIN) n'a pas trouvé de coach
    public static Coach lire(ResultSet rs, String prefixe) throws SQLException {
        // getObject renvoie null si la colonne est NULL en base
        if (rs.getObject(prefixe + "id") == null) {
            // Renvoie null (rien à renvoyer)
            return null;
        }
        // Lit les colonnes (avec le préfixe) et crée le Coach
        return new Coach(rs.getInt(prefixe + "id"), rs.getString(prefixe + "matricule"),
                rs.getString(prefixe + "nom"), rs.getString(prefixe + "prenom"),
                rs.getString(prefixe + "specialite"), rs.getString(prefixe + "telephone"));
    }
}