package dao;

// JDBC
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
// Collections
import java.util.LinkedHashMap;
import java.util.Map;
import util.DatabaseManager;

/**
 * Requêtes AGREGEES (COUNT, SUM, GROUP BY) pour le tableau de bord et les statistiques.
 * Les résultats « libellé -> valeur » sont rangés dans des LinkedHashMap,
 * qui gardent l'ordre du ORDER BY (Chapitre 2).
 */
public class StatsDAO {

    // Période « tout l'historique » : 100 ans en jours
    public static final int TOUT = 36500;

    /**
     * Interface générique interne : comment lire la valeur (colonne 2) d'une ligne.
     * Permet d'écrire UNE seule méthode carte() pour des Integer ET des Double.
     */
    private interface LecteurValeur<V> {
        // Lit la valeur sur la ligne courante
        V lire(ResultSet rs) throws SQLException;
    }

    // ======================= COMPTEURS DU TABLEAU DE BORD =======================

    // Adhérents à l'état ACTIF
    public int adherentsActifs() throws SQLException {
        // COUNT(*) exécuté par la méthode compter()
        return compter("SELECT COUNT(*) FROM adherent WHERE etat = 'ACTIF'");
    }

    // Abonnements actifs qui se terminent dans les 7 prochains jours
    public int abonnementsExpirantBientot() throws SQLException {
        // COUNT(*) exécuté par la méthode compter()
        return compter("SELECT COUNT(*) FROM abonnement WHERE statut = 'ACTIF' "
                + "AND date_fin BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 7 DAY)");
    }

    // Séances prévues aujourd'hui
    public int seancesDuJour() throws SQLException {
        // COUNT(*) exécuté par la méthode compter()
        return compter("SELECT COUNT(*) FROM seance WHERE date_seance = CURDATE()");
    }

    // Taux de fréquentation (%) = présents / inscrits, sur les séances déjà passées de la période
    public int tauxFrequentation(int jours) throws SQLException {
        // Requête SELECT avec des ? (paramètres remplis plus bas : pas d'injection SQL)
        String sql = "SELECT COALESCE(ROUND(100 * SUM(p.present) / COUNT(*)), 0) FROM presence p "
                + "JOIN seance s ON s.id = p.id_seance "
                + "WHERE s.date_seance < CURDATE() AND s.date_seance >= DATE_SUB(CURDATE(), INTERVAL ? DAY)";
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(sql)) {
            // Remplace le 1er ? de la requête par jours
            ps.setInt(1, jours);
            // Exécute le SELECT ; le ResultSet sera fermé automatiquement
            try (ResultSet rs = ps.executeQuery()) {
                // Place le curseur sur la première (et unique) ligne du résultat
                rs.next();
                // Renvoie la valeur de la 1re colonne
                return rs.getInt(1);
            }
        }
    }

    // ======================= REPARTITIONS (GROUP BY + JOINTURES) =======================

    // Activités les plus suivies : nombre d'inscriptions par activité
    public Map<String, Integer> activitesLesPlusSuivies(int jours, int limite) throws SQLException {
        // Requête SELECT avec des ? (paramètres remplis plus bas : pas d'injection SQL)
        String sql = "SELECT act.nom, COUNT(p.id) AS nb FROM presence p "
                + "JOIN seance s ON s.id = p.id_seance JOIN activite act ON act.id = s.id_activite "
                + "WHERE s.date_seance >= DATE_SUB(CURDATE(), INTERVAL ? DAY) "
                + "GROUP BY act.id, act.nom ORDER BY nb DESC LIMIT ?";
        // Lambda : la valeur est un entier
        return carte(sql, new Object[]{jours, limite}, rs -> rs.getInt(2));
    }

    // Fréquentation (présences réelles) par activité
    public Map<String, Integer> frequentationParActivite(int jours) throws SQLException {
        // Requête SELECT avec des ? (paramètres remplis plus bas : pas d'injection SQL)
        String sql = "SELECT act.nom, SUM(p.present) AS nb FROM presence p "
                + "JOIN seance s ON s.id = p.id_seance JOIN activite act ON act.id = s.id_activite "
                + "WHERE s.date_seance >= DATE_SUB(CURDATE(), INTERVAL ? DAY) "
                + "GROUP BY act.id, act.nom ORDER BY nb DESC";
        // Méthode générique carte() ; la lambda lit la colonne 2 comme un entier
        return carte(sql, new Object[]{jours}, rs -> rs.getInt(2));
    }

    // Fréquentation (présences réelles) par coach
    public Map<String, Integer> frequentationParCoach(int jours) throws SQLException {
        // Requête SELECT avec des ? (paramètres remplis plus bas : pas d'injection SQL)
        String sql = "SELECT CONCAT(c.prenom, ' ', c.nom), SUM(p.present) AS nb FROM presence p "
                + "JOIN seance s ON s.id = p.id_seance JOIN coach c ON c.id = s.id_coach "
                + "WHERE s.date_seance >= DATE_SUB(CURDATE(), INTERVAL ? DAY) "
                + "GROUP BY c.id, c.prenom, c.nom ORDER BY nb DESC";
        // Méthode générique carte() ; la lambda lit la colonne 2 comme un entier
        return carte(sql, new Object[]{jours}, rs -> rs.getInt(2));
    }

    // Taux de remplissage moyen (%) par activité = inscrits / places offertes
    public Map<String, Integer> tauxRemplissageParActivite(int jours) throws SQLException {
        // Sous-requête : nombre d'inscrits de chaque séance ; puis moyenne par activité
        String sql = "SELECT act.nom, ROUND(100 * SUM(x.inscrits) / SUM(act.capacite)) AS taux FROM "
                + "(SELECT s.id, s.id_activite, (SELECT COUNT(*) FROM presence p WHERE p.id_seance = s.id) AS inscrits "
                + " FROM seance s WHERE s.date_seance >= DATE_SUB(CURDATE(), INTERVAL ? DAY)) x "
                + "JOIN activite act ON act.id = x.id_activite "
                + "GROUP BY act.id, act.nom ORDER BY taux DESC";
        // Méthode générique carte() ; la lambda lit la colonne 2 comme un entier
        return carte(sql, new Object[]{jours}, rs -> rs.getInt(2));
    }

    // Recettes (DT) par type d'abonnement, sur les abonnements vendus dans la période
    public Map<String, Double> recettesParType(int jours) throws SQLException {
        // Requête SELECT avec des ? (paramètres remplis plus bas : pas d'injection SQL)
        String sql = "SELECT t.libelle, COALESCE(SUM(ab.tarif), 0) AS total FROM type_abonnement t "
                + "LEFT JOIN abonnement ab ON ab.id_type = t.id AND ab.date_debut >= DATE_SUB(CURDATE(), INTERVAL ? DAY) "
                + "GROUP BY t.id, t.libelle ORDER BY total DESC";
        // Lambda : la valeur est un réel
        return carte(sql, new Object[]{jours}, rs -> rs.getDouble(2));
    }

    // Adhérents les plus actifs : nombre de présences
    public Map<String, Integer> adherentsLesPlusActifs(int jours, int limite) throws SQLException {
        // Requête SELECT avec des ? (paramètres remplis plus bas : pas d'injection SQL)
        String sql = "SELECT CONCAT(a.prenom, ' ', a.nom), SUM(p.present) AS nb FROM presence p "
                + "JOIN adherent a ON a.id = p.id_adherent JOIN seance s ON s.id = p.id_seance "
                + "WHERE s.date_seance >= DATE_SUB(CURDATE(), INTERVAL ? DAY) "
                + "GROUP BY a.id, a.prenom, a.nom HAVING nb > 0 ORDER BY nb DESC LIMIT ?";
        // Méthode générique carte() ; la lambda lit la colonne 2 comme un entier
        return carte(sql, new Object[]{jours, limite}, rs -> rs.getInt(2));
    }

    // ======================= OUTILS =======================

    // Exécute un COUNT sans paramètre
    private int compter(String sql) throws SQLException {
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(sql);
             // Exécute le SELECT et récupère le résultat
             ResultSet rs = ps.executeQuery()) {
            // Place le curseur sur la première (et unique) ligne du résultat
            rs.next();
            // Renvoie la valeur de la 1re colonne
            return rs.getInt(1);
        }
    }

    // METHODE GENERIQUE <V> : exécute la requête et range (colonne 1 -> colonne 2) dans une LinkedHashMap
    private <V> Map<String, V> carte(String sql, Object[] parametres, LecteurValeur<V> lecteur) throws SQLException {
        // LinkedHashMap : conserve l'ordre du ORDER BY
        Map<String, V> resultat = new LinkedHashMap<>();
        // Ouvre une connexion ; try-with-resources la fermera automatiquement
        try (Connection connexion = DatabaseManager.getConnection();
             // Prépare la requête paramétrée (les ? seront remplis plus bas)
             PreparedStatement ps = connexion.prepareStatement(sql)) {
            // Boucle sur chaque paramètre
            for (int i = 0; i < parametres.length; i++) {
                // Remplit le ? n° i+1 (les ? sont numérotés à partir de 1) ; setObject choisit le type JDBC
                ps.setObject(i + 1, parametres[i]);
            }
            // Exécute le SELECT ; le ResultSet sera fermé automatiquement
            try (ResultSet rs = ps.executeQuery()) {
                // Parcourt chaque ligne du résultat (next() renvoie false à la fin)
                while (rs.next()) {
                    // Clé = libellé, valeur lue par la lambda
                    resultat.put(rs.getString(1), lecteur.lire(rs));
                }
            }
        }
        // Renvoie la liste construite
        return resultat;
    }
}